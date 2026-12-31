"""Retarget authored keyframes to a Blender armature and export CodeWalker XML."""

import argparse
import math
import sys
from bisect import bisect_right
from pathlib import Path

import bpy
from mathutils import Matrix, Quaternion
from szio.gta5.cwxml import clipdictionary as ycd

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_zombie_motions import CLIPS, MAPPING, quaternion

FPS = 30
TO_BLENDER = Matrix(((1, 0, 0), (0, 0, -1), (0, 1, 0))).to_quaternion()


def joaat(name):
    value = 0
    for byte in name.lower().encode("ascii"):
        value = (value + byte) & 0xFFFFFFFF
        value = (value + (value << 10)) & 0xFFFFFFFF
        value ^= value >> 6
    value = (value + (value << 3)) & 0xFFFFFFFF
    value ^= value >> 11
    return (value + (value << 15)) & 0xFFFFFFFF


def rotation_track(keys, joint, bone, count):
    times = [time for time, _ in keys]
    poses = []
    for _, pose in keys:
        x, y, z, w = quaternion(pose[joint])
        poses.append(Quaternion((w, x, y, z)))

    rest = bone.matrix_local.to_quaternion()
    parent_rest = bone.parent.matrix_local.to_quaternion() if bone.parent else Quaternion()
    author_to_parent = parent_rest.inverted() @ TO_BLENDER
    parent_to_author = author_to_parent.inverted()
    local_rest = parent_rest.inverted() @ rest
    frames = []
    for frame in range(count):
        time = times[-1] * frame / (count - 1)
        end = min(bisect_right(times, time), len(times) - 1)
        start = end - 1
        fraction = (time - times[start]) / (times[end] - times[start])
        pose = poses[start].slerp(poses[end], fraction)
        rotation = author_to_parent @ pose @ parent_to_author @ local_rest
        rotation.normalize()
        if frames and rotation.dot(frames[-1]) < 0:
            rotation.negate()
        frames.append(rotation)
    return frames


def build_dictionary(armature, names):
    dictionary = ycd.ClipDictionary()
    for name in names:
        keys = CLIPS[name]
        duration = keys[-1][0]
        count = math.ceil(duration * FPS) + 1
        animation = ycd.Animation()
        animation.hash = f"{name}_anim"
        animation.unknown1C = f"hash_{(joaat(animation.hash) + 1) & 0xFFFFFFFF:08X}"
        animation.frame_count = count
        animation.sequence_frame_limit = count + FPS
        animation.duration = duration
        sequence = ycd.Animation.SequenceList.Sequence()
        sequence.hash = "hash_00000000"
        sequence.frame_count = count

        for joint, (bone_name, tag) in sorted(MAPPING.items(), key=lambda item: item[1][1]):
            track = ycd.Animation.BoneIdList.BoneId()
            track.bone_id = tag
            track.track = 1  # Bone rotation.
            track.format = 1  # Quaternion.
            animation.bone_ids.append(track)
            frames = rotation_track(keys, joint, armature.data.bones[bone_name], count)
            data = ycd.Animation.SequenceDataList.SequenceData()
            for component in ("x", "y", "z", "w"):
                channel = ycd.ChannelsList.RawFloat()
                channel.values = [getattr(frame, component) for frame in frames]
                data.channels.append(channel)
            sequence.sequence_data.append(data)

        animation.sequences.append(sequence)
        dictionary.animations.append(animation)
        clip = ycd.ClipsList.ClipAnimation()
        clip.hash = name
        clip.name = f"pack:/{name}"
        clip.animation_hash = animation.hash
        clip.end_time = duration
        clip.rate = 1.0
        dictionary.clips.append(clip)
    return dictionary


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--armature", required=True, help="Name of the armature in the opened .blend")
    parser.add_argument("--clip", choices=CLIPS, action="append")
    parser.add_argument("output", type=Path, help="Output .ycd.xml file")
    args = parser.parse_args(sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else [])
    if not args.output.name.endswith(ycd.YCD.file_extension):
        parser.error("the output must use the .ycd.xml extension")
    armature = bpy.data.objects.get(args.armature)
    if armature is None or armature.type != "ARMATURE":
        parser.error(f"armature not found: {args.armature}")
    unavailable = [name for name, _ in MAPPING.values() if name not in armature.data.bones]
    if unavailable:
        parser.error(f"missing armature bones: {', '.join(unavailable)}")
    names = dict.fromkeys(args.clip or CLIPS)
    ycd.YCD.write_xml(build_dictionary(armature, names), str(args.output))
    print(f"{len(names)} clips written to {args.output}")


if __name__ == "__main__":
    main()
