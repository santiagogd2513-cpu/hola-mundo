"""Author original local-rotation tracks on a neutral rig. Run to write a glTF preview."""
import base64
import json
import math
import struct
from pathlib import Path

# Parent index, joint translation in metres. The preview rig is independent of GTA assets.
JOINTS = {
    "pelvis": (None, (0, 0.95, 0)),
    "spine": ("pelvis", (0, 0.15, 0)),
    "chest": ("spine", (0, 0.22, 0)),
    "head": ("chest", (0, 0.32, 0)),
    "arm.L": ("chest", (0.20, 0.16, 0)),
    "forearm.L": ("arm.L", (0, -0.30, 0)),
    "arm.R": ("chest", (-0.20, 0.16, 0)),
    "forearm.R": ("arm.R", (0, -0.30, 0)),
    "thigh.L": ("pelvis", (0.11, 0, 0)),
    "shin.L": ("thigh.L", (0, -0.46, 0)),
    "thigh.R": ("pelvis", (-0.11, 0, 0)),
    "shin.R": ("thigh.R", (0, -0.46, 0)),
}

# GTA skeleton names and tags corresponding to the authoring joints.
MAPPING = dict(zip(JOINTS, [
    ("SKEL_Pelvis", 11816), ("SKEL_Spine0", 23553), ("SKEL_Spine3", 24818),
    ("SKEL_Head", 31086), ("SKEL_L_UpperArm", 45509), ("SKEL_L_Forearm", 61163),
    ("SKEL_R_UpperArm", 40269), ("SKEL_R_Forearm", 43810), ("SKEL_L_Thigh", 58271),
    ("SKEL_L_Calf", 63931), ("SKEL_R_Thigh", 51826), ("SKEL_R_Calf", 36864),
]))


def pose(spine, chest, head, arms, legs, pelvis=(0, 0, 0)):
    left, elbow_l, right, elbow_r = arms
    thigh_l, knee_l, thigh_r, knee_r = legs
    return dict(zip(JOINTS, (
        pelvis, spine, chest, head,
        (left, 0, 9), (elbow_l, 0, 0), (right, 0, -9), (elbow_r, 0, 0),
        (thigh_l, 0, 0), (knee_l, 0, 0), (thigh_r, 0, 0), (knee_r, 0, 0),
    )))


idle = pose((13, -5, 4), (7, 2, -4), (-12, 7, 9), (-21, -25, -32, -31), (-4, 9, 6, 12))
drag_a = pose((17, -9, 9), (5, 7, -3), (-10, -4, 13), (-45, -38, -16, -22), (-26, 8, 19, 12), (2, 8, 6))
drag_b = pose((24, 2, 14), (6, 4, 2), (2, -9, 10), (-38, -27, -17, -19), (-3, 16, 12, 26), (3, 2, 12))
drag_c = pose((13, 8, -5), (8, -6, 3), (-13, 8, -3), (-16, -22, -51, -36), (19, 19, -25, 22), (-3, -7, -4))
drag_d = pose((21, -1, 1), (6, -3, -6), (-7, 10, 5), (-23, -23, -44, -25), (11, 15, 3, 17))
reach_a = pose((24, -14, 8), (10, 6, -5), (-20, 4, 4), (-77, -33, -49, -38), (-41, 29, 29, 33))
reach_b = pose((25, 14, -8), (8, -7, 5), (-19, -4, -5), (-53, -41, -82, -34), (30, 29, -42, 27))
clutch = pose((28, 11, -7), (13, 13, 6), (33, -17, -4), (-67, -88, -48, -102), (-13, 25, 9, 24))
fold = pose((47, -9, 8), (14, 5, 9), (24, 3, 9), (-47, -102, -53, -76), (-21, 34, -14, 36))
snap = pose((-20, 13, 4), (-3, 10, -6), (-39, -10, -9), (12, -20, 17, -33), (-15, 12, 9, 18))
lunge = pose((39, -9, -1), (11, 5, 8), (16, 8, -7), (-97, -58, -79, -69), (-32, 15, 18, 37))
bite = pose((34, -7, -3), (8, 4, 3), (31, -5, 8), (-70, -90, -66, -90), (-23, 15, 12, 31))
recoil = pose((-21, 18, 11), (-7, 8, 4), (-19, -22, 13), (-87, -42, -36, -76), (11, 38, -30, 19))
hurt = pose((31, 21, 13), (11, -18, 4), (29, 6, 15), (-33, -45, -72, -97), (-19, 46, 12, 22))

CLIPS = {
    "zombie_idle": [(0, idle), (0.65, drag_b), (1.2, idle)],
    "zombie_walk": [(0, drag_a), (0.34, drag_b), (0.68, drag_c), (1.06, drag_d), (1.42, drag_a)],
    "franklin_infected_walk": [(0, drag_a), (0.32, drag_b), (0.55, drag_b), (0.83, drag_c),
                               (1.17, drag_d), (1.51, drag_a)],
    "zombie_pursuit": [(0, reach_a), (0.22, drag_b), (0.43, reach_b), (0.65, drag_d), (0.86, reach_a)],
    "zombie_bite": [(0, idle), (0.24, reach_a), (0.49, lunge), (0.67, bite), (0.83, bite), (1.19, idle)],
    "zombie_bite_reaction": [(0, idle), (0.42, idle), (0.58, recoil), (0.79, clutch), (1.16, hurt), (1.43, idle)],
    "zombie_transformation": [(0, idle), (0.36, clutch), (0.58, fold), (0.91, clutch), (1.15, fold),
                              (1.64, hurt), (2.15, snap), (2.49, drag_b), (3.30, idle)],
    "zombie_impact_recovery": [(0, hurt), (0.35, fold), (0.63, hurt), (0.9, drag_b), (1.25, idle)],
}


def quaternion(angles):
    x, y, z = map(lambda a: math.radians(a) / 2, angles)
    sx, sy, sz = math.sin(x), math.sin(y), math.sin(z)
    cx, cy, cz = math.cos(x), math.cos(y), math.cos(z)
    return (sx * cy * cz - cx * sy * sz, cx * sy * cz + sx * cy * sz,
            cx * cy * sz - sx * sy * cz, cx * cy * cz + sx * sy * sz)


def export():
    raw = bytearray()
    views, accessors = [], []

    def accessor(values, width, bounds=False):
        flat = [component for vector in values for component in vector]
        blob = struct.pack(f"<{len(flat)}f", *flat)
        views.append(dict(buffer=0, byteOffset=len(raw), byteLength=len(blob)))
        raw.extend(blob)
        item = dict(bufferView=len(views) - 1, componentType=5126,
                    count=len(values), type={1: "SCALAR", 4: "VEC4"}[width])
        if bounds:
            item.update(min=[min(flat)], max=[max(flat)])
        accessors.append(item)
        return len(accessors) - 1

    names = list(JOINTS)
    nodes = []
    for name, (_, position) in JOINTS.items():
        node = dict(name=name, translation=position)
        children = [names.index(child) for child, (parent, _) in JOINTS.items() if parent == name]
        if children:
            node["children"] = children
        nodes.append(node)

    animations = []
    for label, keys in CLIPS.items():
        assert all(a[0] < b[0] for a, b in zip(keys, keys[1:]))
        clock = accessor([(time,) for time, _ in keys], 1, True)
        samplers, channels = [], []
        for node, name in enumerate(names):
            rotations = [quaternion(frame[name]) for _, frame in keys]
            assert all(abs(sum(v * v for v in q) - 1) < 1e-9 for q in rotations)
            samplers.append(dict(input=clock, output=accessor(rotations, 4), interpolation="LINEAR"))
            channels.append(dict(sampler=node, target=dict(node=node, path="rotation")))
        animations.append(dict(name=label, samplers=samplers, channels=channels))

    gltf = dict(asset={"version": "2.0", "generator": "Los Santos Zombi"},
                scene=0, scenes=[{"nodes": [0]}], nodes=nodes, animations=animations,
                buffers=[dict(byteLength=len(raw), uri="data:application/octet-stream;base64," +
                              base64.b64encode(raw).decode("ascii"))],
                bufferViews=views, accessors=accessors)
    Path(__file__).with_name("zombie_motions.gltf").write_text(json.dumps(gltf, indent=2) + "\n")


if __name__ == "__main__":
    export()
