"""Build the editable animation rig with: blender -b --factory-startup -t 2 -P this_file.py."""
import sys
from pathlib import Path

import bpy
from mathutils import Matrix, Quaternion, Vector

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from build_zombie_motions import CLIPS, JOINTS, MAPPING, quaternion

TO_BLENDER = Matrix(((1, 0, 0), (0, 0, -1), (0, 1, 0)))
FPS = 30

bpy.ops.wm.read_factory_settings(use_empty=True)
rig_data = bpy.data.armatures.new("Los Santos Zombi")
rig = bpy.data.objects.new("Rig de animaciones", rig_data)
bpy.context.collection.objects.link(rig)
bpy.context.view_layer.objects.active = rig
rig.select_set(True)
rig.show_in_front = True
bpy.ops.object.mode_set(mode="EDIT")

origins = {}
for name, (parent, offset) in JOINTS.items():
    label, _ = MAPPING[name]
    bone = rig_data.edit_bones.new(label)
    origins[name] = origins.get(parent, Vector()) + TO_BLENDER @ Vector(offset)
    bone.head = origins[name]
    child = next((joint for joint, (linked, _) in JOINTS.items() if linked == name), None)
    if child:
        bone.tail = bone.head + TO_BLENDER @ Vector(JOINTS[child][1])
    else:
        bone.tail = bone.head + Vector((0, 0, -0.18 if name.startswith(("forearm", "shin")) else 0.18))
    if parent:
        bone.parent = rig_data.edit_bones[MAPPING[parent][0]]

bpy.ops.object.mode_set(mode="POSE")
rig.animation_data_create()
bases = {}
for joint, (label, tag) in MAPPING.items():
    rig_data.bones[label]["rage_bone_tag"] = tag
    pose_bone = rig.pose.bones[label]
    pose_bone.rotation_mode = "QUATERNION"
    bases[joint] = pose_bone.bone.matrix_local.to_3x3().inverted() @ TO_BLENDER

for name, keys in CLIPS.items():
    action = bpy.data.actions.new(name)
    action.use_fake_user = True
    rig.animation_data.action = action
    for seconds, pose in keys:
        frame = 1 + seconds * FPS
        for joint, axes in pose.items():
            x, y, z, w = quaternion(axes)
            basis = bases[joint]
            rotation = basis @ Quaternion((w, x, y, z)).to_matrix() @ basis.inverted()
            bone = rig.pose.bones[MAPPING[joint][0]]
            value = rotation.to_quaternion()
            value.make_compatible(bone.rotation_quaternion)
            bone.rotation_quaternion = value
            bone.keyframe_insert(data_path="rotation_quaternion", frame=frame, group=bone.name)
    for curve in action.fcurves:
        for key in curve.keyframe_points:
            key.interpolation = "LINEAR"

rig.animation_data.action = bpy.data.actions["franklin_infected_walk"]
scene = bpy.context.scene
scene.render.fps = FPS
scene.frame_end = 101
scene.frame_set(1)
bpy.ops.object.mode_set(mode="OBJECT")
bpy.context.preferences.filepaths.save_version = 0
bpy.ops.wm.save_as_mainfile(filepath=str(HERE / "zombie_motions.blend"), compress=True)
