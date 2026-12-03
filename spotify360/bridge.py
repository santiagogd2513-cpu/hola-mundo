"""Pair the Xbox title with Spotify through a phone browser."""

import base64
import hashlib
import ipaddress
import json
import os
import secrets
import socketserver
import threading
import time
from dataclasses import dataclass
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlencode, urlsplit
from urllib.request import Request, urlopen

import qrcode

PAIR_TTL = 300


@dataclass
class Session:
    state: str
    verifier: str
    expires: float
    status: str = "WAIT"
    refresh_token: str = ""


class Pairing:
    def __init__(self, origin, client_id):
        self.origin = origin
        self.client_id = client_id
        self.redirect = origin + "/callback"
        self.lock = threading.Lock()
        self.sessions = {}

    def prune(self):
        now = time.monotonic()
        for key, item in list(self.sessions.items()):
            if now >= item.expires:
                del self.sessions[key]

    def console(self, command, key):
        with self.lock:
            self.prune()
            if command == "NEW" and not key:
                if len(self.sessions) >= 64:
                    return "ERROR"
                key = secrets.token_urlsafe(24)
                item = Session(secrets.token_urlsafe(24), secrets.token_urlsafe(48),
                               time.monotonic() + PAIR_TTL)
                qr = qrcode.QRCode(error_correction=qrcode.constants.ERROR_CORRECT_M, border=4)
                qr.add_data(self.origin + "/link?" + urlencode({"k": key}))
                matrix = qr.get_matrix()
                if len(matrix) > 49:
                    return "ERROR"
                self.sessions[key] = item
                pixels = "".join("1" if cell else "0" for row in matrix for cell in row)
                return f"QR {key} {len(matrix)} {pixels}"
            if command == "STATUS":
                item = self.sessions.get(key)
                return item.status if item else "EXPIRED"
            if command == "DELETE" and key:
                self.sessions.pop(key, None)
                return "OK"
            return "ERROR"

    def authorize(self, key):
        with self.lock:
            self.prune()
            item = self.sessions.get(key)
            if not item or item.status != "WAIT":
                return None
            challenge = base64.urlsafe_b64encode(hashlib.sha256(item.verifier.encode()).digest())
            return "https://accounts.spotify.com/authorize?" + urlencode({
                "client_id": self.client_id, "response_type": "code",
                "redirect_uri": self.redirect, "state": item.state,
                "code_challenge_method": "S256", "code_challenge": challenge.rstrip(b"="),
                "scope": "user-read-private",
            })

    def callback(self, state, code):
        with self.lock:
            self.prune()
            item = next((s for s in self.sessions.values()
                         if s.status == "WAIT" and secrets.compare_digest(s.state, state)), None)
            if not item:
                return False
            item.status = "CHECK" if code else "DENIED"
        if not code:
            return False
        try:
            request = Request("https://accounts.spotify.com/api/token", data=urlencode({
                "grant_type": "authorization_code", "code": code, "redirect_uri": self.redirect,
                "client_id": self.client_id, "code_verifier": item.verifier,
            }).encode())
            with urlopen(request, timeout=8) as response:
                tokens = json.load(response)
            request = Request("https://api.spotify.com/v1/me", headers={
                "Authorization": "Bearer " + tokens["access_token"],
            })
            with urlopen(request, timeout=8) as response:
                profile = json.load(response)
            refresh_token = tokens["refresh_token"]
            if not profile.get("id") or not refresh_token:
                raise ValueError("Missing Spotify account data")
        except (OSError, ValueError, KeyError, TypeError):
            with self.lock:
                item.status = "ERROR"
            return False
        with self.lock:
            self.prune()
            if not any(session is item for session in self.sessions.values()):
                return False
            item.status = "LINKED"
            item.verifier = ""
            item.refresh_token = refresh_token
            item.expires = time.monotonic() + 12 * 60 * 60
            return True


class ConsoleRequest(socketserver.StreamRequestHandler):
    def handle(self):
        self.connection.settimeout(3)
        try:
            line = self.rfile.readline(100).decode("ascii").strip()
            command, _, key = line.partition(" ")
            self.wfile.write((self.server.pairing.console(command, key) + "\n").encode())
        except (OSError, UnicodeError):
            return


class PhoneRequest(BaseHTTPRequestHandler):
    def log_message(self, *_):
        # Authorization codes and pairing URLs must stay out of access logs.
        pass

    def reply(self, status, message, location=None):
        body = message.encode()
        self.send_response(status)
        self.send_header("Content-Type", "text/plain; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("Referrer-Policy", "no-referrer")
        if location:
            self.send_header("Location", location)
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        try:
            url = urlsplit(self.path)
            query = parse_qs(url.query, max_num_fields=12) if len(url.query) < 4096 else {}
        except ValueError:
            return self.reply(400, "Enlace inválido.")
        if url.path == "/link":
            destination = self.server.pairing.authorize(query.get("k", [""])[0])
            if destination:
                return self.reply(302, "Abriendo Spotify…", destination)
            return self.reply(410, "Abre un nuevo QR en tu Xbox 360.")
        if url.path == "/callback":
            # Provider state is an ASCII base64url token.
            state = query.get("state", [""])[0]
            code = "" if "error" in query else query.get("code", [""])[0]
            if state.isascii() and self.server.pairing.callback(state, code):
                return self.reply(200, "Cuenta vinculada. Puedes volver a tu Xbox 360.")
            return self.reply(400, "No se pudo vincular. Genera otro QR en tu Xbox 360.")
        return self.reply(404, "Página no encontrada.")


def main():
    origin = os.environ["SPOTIFY360_ORIGIN"].rstrip("/")
    parsed = urlsplit(origin)
    if (not origin.isascii() or parsed.scheme != "https" or not parsed.hostname
            or parsed.username or parsed.password or parsed.path or parsed.query or parsed.fragment):
        raise SystemExit("SPOTIFY360_ORIGIN debe ser un origen HTTPS sin ruta.")
    lan_ip = ipaddress.IPv4Address(os.environ["SPOTIFY360_LAN_IP"])
    if not any(lan_ip in ipaddress.IPv4Network(block)
               for block in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")):
        raise SystemExit("SPOTIFY360_LAN_IP debe ser la IP privada de la red local.")
    pairing = Pairing(origin, os.environ["SPOTIFY_CLIENT_ID"])
    with socketserver.ThreadingTCPServer((str(lan_ip), 8766), ConsoleRequest) as console:
        console.pairing = pairing
        threading.Thread(target=console.serve_forever, daemon=True).start()
        with ThreadingHTTPServer(("127.0.0.1", 8765), PhoneRequest) as phone:
            phone.pairing = pairing
            phone.serve_forever()


if __name__ == "__main__":
    main()
