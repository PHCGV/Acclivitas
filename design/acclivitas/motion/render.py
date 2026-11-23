"""Generate the Acclivitas 3D scene, its keyed clips and Android WebP assets.

Run with Blender 4.5 in background mode. FFmpeg encodes the rendered PNGs.
"""
import argparse
import math
from pathlib import Path
import subprocess
import sys

import bpy
from mathutils import Euler, Vector


CLIPS = {
    "wave": 20, "guide": 20, "think": 18, "listen": 18, "speak": 20,
    "focus": 16, "celebrate": 22, "correct": 20, "error": 20, "reward": 20,
}
# Finger joint angles progress from the palm outwards. Positive curls face the viewer.
OPEN = ((-5, 5, 6), (-2, 4, 5), (4, 5, 8), (7, 8, 10))
CURL = ((52, 71, 56), (58, 71, 60), (62, 78, 58), (69, 74, 59))
FIST = ((69, 78, 48), (73, 80, 45), (77, 82, 42), (80, 78, 38))
POINT = (OPEN[0], *CURL[1:])
RELAXED = ((27, 33, 19), (30, 36, 19), (34, 39, 21), (39, 41, 26))
POSES = {
    "wave": OPEN,
    "guide": POINT,
    "think": ((24, 49, 28), (46, 62, 36), *FIST[2:]),
    "listen": ((17, 38, 23), (14, 35, 22), (20, 41, 26), (27, 46, 28)),
    "speak": ((32, 38, 14), (38, 40, 20), (55, 60, 28), (64, 61, 26)),
    "focus": ((2, 5, 6), (0, 3, 6), (2, 5, 8), (5, 7, 11)),
    "celebrate": (OPEN[0], OPEN[1], CURL[2], CURL[3]),
    "correct": FIST,
    "error": (OPEN[0], *FIST[1:]),
}
# X tips toward the camera, Y tilts across the screen, Z turns the palm.
SETTLED_WRIST = {
    "wave": (0, -6, 0),
    "guide": (3, -58, 9),
    "think": (9, 25, 23),
    "listen": (8, 26, 37),
    "speak": (4, -28, -17),
    "focus": (0, 0, 11),
    "celebrate": (-4, -12, -12),
    "correct": (3, 58, 23),
    "error": (0, 0, 12),
}



def material(name, hex_color, roughness=.48, metal=0):
    def linear(v):
        return v / 12.92 if v <= .04045 else ((v + .055) / 1.055) ** 2.4

    rgb = [linear(int(hex_color[i:i + 2], 16) / 255) for i in (0, 2, 4)]
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*rgb, 1)
    mat.use_nodes = True
    shader = mat.node_tree.nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = (*rgb, 1)
    shader.inputs["Roughness"].default_value = roughness
    shader.inputs["Metallic"].default_value = metal
    return mat


def mount(obj, name, parent, at, mat=None):
    obj.name = name
    obj.parent = parent
    obj.location = at
    if mat is not None:
        obj.data.materials.append(mat)
    if obj.type == "MESH":
        for face in obj.data.polygons:
            face.use_smooth = True
    return obj


def pivot(name, parent=None, at=(0, 0, 0)):
    obj = bpy.data.objects.new(name, None)
    bpy.context.collection.objects.link(obj)
    return mount(obj, name, parent, at)


def oval(name, parent, at, scale, mat):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=24, ring_count=16)
    obj = mount(bpy.context.object, name, parent, at, mat)
    obj.scale = scale
    return obj


def rounded_palm(parent, mat):
    """Continuous rounded palm and narrow wrist from a smooth section profile."""
    slices = (
        (.12, .31, .16), (.15, .40, .23), (.26, .43, .25), (.48, .47, .27),
        (.70, .59, .30), (.93, .63, .32), (1.17, .65, .32),
        (1.38, .63, .29), (1.51, .56, .24), (1.58, .38, .15), (1.61, .13, .08),
    )
    n = 32
    vertices = []
    for z, wide, depth in slices:
        for index in range(n):
            angle = 2 * math.pi * index / n
            c, s = math.cos(angle), math.sin(angle)
            vertices.append((wide * math.copysign(abs(c)**.78, c),
                             depth * math.copysign(abs(s)**.84, s), z))
    faces = [tuple(reversed(range(n)))]
    for row in range(len(slices) - 1):
        for i in range(n):
            a = row * n + i
            b = row * n + (i + 1) % n
            faces.append((a, b, b + n, a + n))
    faces.append(tuple(range(len(vertices) - n, len(vertices))))
    mesh = bpy.data.meshes.new("Palm volume")
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new("Palm", mesh)
    bpy.context.collection.objects.link(obj)
    mount(obj, "Palm and wrist", parent, (0, 0, 0), mat)
    obj.modifiers.new("Soft volume", "SUBSURF").levels = 2


def finger(name, parent, at, length, width, skin):
    base = pivot(f"{name} base", parent, at)
    armature = bpy.data.armatures.new(f"{name} bones")
    rig = bpy.data.objects.new(f"{name} rig", armature)
    bpy.context.collection.objects.link(rig)
    mount(rig, rig.name, base, (0, 0, 0))
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.mode_set(mode="EDIT")
    boundaries = (0, .42 * length, .73 * length, length)
    previous = None
    for index, (start, end) in enumerate(zip(boundaries, boundaries[1:])):
        bone = armature.edit_bones.new(f"{name} {index + 1}")
        bone.head = (0, 0, start)
        bone.tail = (0, 0, end)
        if previous is not None:
            bone.parent = previous
            bone.use_connect = True
        previous = bone
    bpy.ops.object.mode_set(mode="OBJECT")
    bones = list(rig.pose.bones)
    for bone in bones:
        bone.rotation_mode = "XYZ"

    rings = 22
    sides = 20
    shaft_end = length - .43 * width
    tip_radius = .79 * width
    sections = [
        (z, width * (1 - .21 * min(1, max(0, z / shaft_end))))
        for z in (-.58 * width, *(shaft_end * i / rings for i in range(rings + 1)))
    ]
    for i in range(1, 7):
        angle = math.pi * i / 14
        sections.append((shaft_end + tip_radius * math.sin(angle), tip_radius * math.cos(angle)))
    vertices = [
        (r * math.cos(math.tau * i / sides), .96 * r * math.sin(math.tau * i / sides), z)
        for z, r in sections for i in range(sides)
    ]
    faces = [tuple(reversed(range(sides)))]
    for row in range(len(sections) - 1):
        for i in range(sides):
            a = row * sides + i
            b = row * sides + (i + 1) % sides
            faces.append((a, b, b + sides, a + sides))
    tip = len(vertices)
    vertices.append((0, 0, shaft_end + tip_radius))
    last = tip - sides
    faces.extend((last + i, last + (i + 1) % sides, tip) for i in range(sides))

    mesh = bpy.data.meshes.new(f"{name} continuous surface")
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    digit = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(digit)
    mount(digit, name, base, (0, 0, 0), skin)
    groups = [digit.vertex_groups.new(name=bone.name) for bone in bones]

    def blend(z, joint):
        t = min(1, max(0, (z - joint) / (.40 * length) + .5))
        return t * t * (3 - 2 * t)

    for row, (z, _) in enumerate(sections):
        first, second = (blend(z, joint) for joint in boundaries[1:3])
        for group, weight in zip(groups, (1 - first, first - second, second)):
            if weight > 0:
                group.add(list(range(row * sides, (row + 1) * sides)), weight, "REPLACE")
    groups[-1].add([tip], 1, "REPLACE")
    deform = digit.modifiers.new("Smooth curl", "ARMATURE")
    deform.object = rig
    deform.use_deform_preserve_volume = True
    digit.modifiers.new("Soft silhouette", "SUBSURF").levels = 1
    return [base, *bones[1:]]


def stroke(name, parent, points, width, mat):
    curve = bpy.data.curves.new(name, "CURVE")
    curve.dimensions = "3D"
    curve.bevel_depth = width
    curve.bevel_resolution = 4
    curve.use_fill_caps = True
    spline = curve.splines.new("BEZIER")
    spline.bezier_points.add(len(points) - 1)
    for p, position in zip(spline.bezier_points, points):
        p.co = position
        p.handle_left_type = p.handle_right_type = "AUTO"
    obj = bpy.data.objects.new(name, curve)
    bpy.context.collection.objects.link(obj)
    return mount(obj, name, parent, (0, 0, 0), mat)


def light(name, position, power, size, color):
    source = bpy.data.lights.new(name, "AREA")
    source.energy, source.shape, source.size, source.color = power, "DISK", size, color
    obj = bpy.data.objects.new(name, source)
    bpy.context.collection.objects.link(obj)
    obj.location = position
    obj.rotation_euler = (Vector((0, 0, 1.2)) - obj.location).to_track_quat("-Z", "Y").to_euler()


def build_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = 12
    scene.cycles.use_denoising = True
    scene.cycles.max_bounces = 4
    scene.render.threads_mode = "FIXED"
    scene.render.threads = 5
    scene.render.resolution_x = scene.render.resolution_y = 320
    scene.render.resolution_percentage = 100
    scene.render.fps = 20
    scene.render.film_transparent = True
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.exposure = .23
    world = bpy.data.worlds.new("Cool soft fill")
    scene.world = world
    world.use_nodes = True
    world.node_tree.nodes.get("Background").inputs["Strength"].default_value = .32

    lens = bpy.data.cameras.new("Liva · portrait")
    camera = bpy.data.objects.new("Liva · portrait", lens)
    bpy.context.collection.objects.link(camera)
    lens.type, lens.ortho_scale = "ORTHO", 3.15
    camera.location = (2.1, -9, 3.55)
    camera.rotation_euler = (Vector((-.06, 0, 1.16)) - camera.location).to_track_quat("-Z", "Y").to_euler()
    scene.camera = camera
    light("Key · softbox", (-3.3, -4.8, 5.5), 290, 4.0, (1, .91, .82))
    light("Fill · sky", (3.4, -4.0, 2.8), 145, 3.2, (.68, .84, 1))
    light("Rim · cool", (1.2, 3.0, 4.4), 270, 3.0, (.76, .92, 1))

    skin = material("Liva blue", "2587D0")
    navy = material("Face", "102B47")
    highlight = material("Eye highlights", "E0F4FF", .3)
    root = pivot("Liva")
    rounded_palm(root, skin)
    fingers = [
        finger(name, root, (x, -.015, z), length, radius, skin)
        for name, x, z, length, radius in (
            ("Index", -.46, 1.41, .70, .159), ("Middle", -.145, 1.48, .77, .157),
            ("Ring", .163, 1.46, .69, .151), ("Pinky", .453, 1.36, .59, .135),
        )
    ]
    thumb = finger("Thumb", root, (-.51, -.018, .96), .66, .175, skin)
    eyes = []
    for x in (-.20, .20):
        eye = pivot("Eye", root, (x, -.323, 1.13))
        oval("Pupil", eye, (0, 0, 0), (.055, .033, .083), navy)
        oval("Glint", eye, (-.015, -.03, .025), (.014, .01, .018), highlight)
        eyes.append(eye)
    mouth = pivot("Mouth", root, (0, -.328, .945))
    smile = stroke("Smile", mouth, ((-.124, 0, .04), (0, -.006, -.022), (.124, 0, .04)), .023, navy)
    speaking = oval("Speaking", mouth, (0, 0, 0), (.071, .021, .067), navy)
    return root, fingers, thumb, eyes, mouth, smile, speaking, skin


def make_coin():
    gold = material("Soft gold", "FFB941", .31, .32)
    edge = material("Gold bevel", "F4A939", .40, .36)
    ink = material("Clock engraving", "875013", .49, .18)
    root = pivot("Time token")

    def disc(name, radius, depth, y, mat):
        bpy.ops.mesh.primitive_cylinder_add(vertices=64, radius=radius, depth=depth)
        obj = mount(bpy.context.object, name, root, (0, y, 0), mat)
        obj.rotation_euler.x = math.pi / 2
        bevel = obj.modifiers.new("Rounded edge", "BEVEL")
        bevel.width, bevel.segments = .04, 4
        obj.modifiers.new("Face normals", "WEIGHTED_NORMAL")

    disc("Token edge", .98, .31, 0, edge)
    disc("Token face", .89, .13, -.14, gold)
    disc("Token reverse", .89, .13, .14, gold)
    points = [(math.cos(i * math.tau / 24) * .56, -.219, math.sin(i * math.tau / 24) * .56)
              for i in range(25)]
    stroke("Clock rim", root, points, .024, ink)
    stroke("Clock hands", root, ((0, -.222, .36), (0, -.228, 0), (.28, -.222, -.16)), .057, ink)
    for i in range(12):
        a = i * math.tau / 12
        oval("Clock tick", root, (.68 * math.cos(a), -.213, .68 * math.sin(a)), (.028, .019, .028), ink)
    return root


def key(obj, frame, props):
    for prop in props:
        obj.keyframe_insert(data_path=prop, frame=frame)


def make_sparks(parent):
    gold = material("Celebration", "FFD36B", .36, .15)
    sparks = []
    for at in ((-1.03, -.05, 1.92), (.92, .02, 1.83), (.88, -.12, 2.10)):
        obj = pivot("Celebration spark", parent, at)
        oval("Vertical beam", obj, (0, 0, 0), (.023, .023, .16), gold)
        oval("Horizontal beam", obj, (0, 0, 0), (.105, .023, .023), gold)
        sparks.append(obj)
    return sparks


def ease(value):
    t = min(1, max(0, value))
    return t * t * (3 - 2 * t)


def animate_hand(name, count, rig):
    root, fingers, thumb, eyes, mouth, smile, speaking, skin = rig
    colors = {"correct": "39C990", "error": "F77B77"}
    sparks = make_sparks(root) if name == "celebrate" else []
    if name == "correct":
        thumb[0].location = (-.57, -.15, 1.12)
        thumb[0].scale = (1.04, 1.04, 1.30)
    if name in colors:
        tint = material(name, colors[name])
        skin.node_tree.nodes.get("Principled BSDF").inputs["Base Color"].default_value = tint.diffuse_color
    initial_fingers = FIST if name == "correct" else RELAXED
    center = Vector((0, 0, 1.14))
    for frame in range(1, count + 1):
        # Form the hand first, then move it and leave five frames on the resting silhouette.
        t = min(1, (frame - 1) / (count - 5))
        shape = ease(t / .33)
        turn = ease((t - .08) / .36)
        lift = ease((t - .23) / .42)
        phase = min(1, max(0, (t - .28) / .64))
        accent = math.sin(math.pi * phase)
        sway = math.sin(math.tau * phase) * accent
        mouth_motion = math.sin(2 * math.tau * phase) * accent
        x, y, z = SETTLED_WRIST[name]
        x -= 6 * (1 - turn)
        y *= .48 + .52 * turn
        z *= .43 + .57 * turn
        dx, dz = 0, 0
        if name == "wave":
            y += 24 * sway
            dx, dz = .10 * sway, .10 * accent
        if name == "error":
            y += 13 * sway
            z -= 11 * sway
            dx = .20 * sway
        if name == "guide":
            dx, dz = -.13 * lift, -.08 * lift
        if name == "listen":
            x += 7 * accent
            z += 10 * accent
            dx, dz = .11 * lift, .06 * lift
        if name == "think":
            y += 6 * accent
            dz = -.07 * lift
        if name == "speak":
            x += 8 * mouth_motion
        if name == "celebrate":
            y += 8 * sway
            z += 13 * accent
            dz = .20 * accent
        if name == "correct":
            y += 5 * accent
            dz = .14 * accent
        if name == "focus":
            dz = .07 * (1 - lift)
        angles = Euler(tuple(math.radians(a) for a in (x, y, z)), "XYZ")
        root.rotation_euler = angles
        root.location = center - angles.to_matrix() @ center + Vector((dx, 0, dz))
        key(root, frame, ("rotation_euler", "location"))

        for index, joints in enumerate(fingers):
            for n, joint in enumerate(joints):
                start = initial_fingers[index][n]
                bend = start + (POSES[name][index][n] - start) * shape
                splay = (index - 1.5) * (5 + shape)
                if name == "celebrate" and index < 2:
                    splay += (-12 if index == 0 else 12) * shape
                if name == "guide" and index == 0:
                    splay -= 29 * lift
                if name == "error" and index == 0:
                    splay = 17 * sway
                if name == "speak" and index < 2:
                    bend -= 12 * mouth_motion
                    splay += 4
                joint.rotation_euler = (math.radians(bend), math.radians(splay) if n == 0 else 0, 0)
                key(joint, frame, ("rotation_euler",))

        thumb_x, thumb_y, thumb_mid, thumb_tip = {
            "correct": (44 - 34 * lift, 63 - 68 * lift - y, 46 - 40 * lift, 26 - 21 * lift),
            "guide": (32, -17, 36, 19),
            "error": (46, -18, 42, 26),
            "think": (27 + 7 * lift, -17 - 5 * lift, 24, 18),
            "listen": (19 + 9 * accent, -41, 28, 18),
            "speak": (26 + 16 * mouth_motion, -31 + 14 * mouth_motion, 23, 18),
        }.get(name, (15, -55, 18, 14))
        thumb[0].rotation_euler = (math.radians(thumb_x), math.radians(thumb_y), 0)
        thumb[1].rotation_euler.x = math.radians(thumb_mid)
        thumb[2].rotation_euler.x = math.radians(thumb_tip)
        for joint in thumb:
            key(joint, frame, ("rotation_euler",))
        blink = max(0, 1 - abs(t - .18) / .10) if name in ("wave", "guide", "think", "focus") else 0
        for eye in eyes:
            gaze = .82 if name in ("focus", "think") else 1.07 if name == "celebrate" else 1
            eye.scale.z = gaze * (1 - .87 * blink)
            key(eye, frame, ("scale",))
        mouth.rotation_euler.y = math.radians((-9 if name == "error" else 3) * accent - .35 * y)
        mouth.scale.x = .86 + .14 * accent if name == "think" else 1
        mouth.scale.z = .50 if name in ("error", "focus") else 1.25 if name == "celebrate" else 1
        for i, spark in enumerate(sparks):
            expansion = math.sin(math.pi * min(1, max(0, (phase - i * .07) / .82)))
            spark.scale = (max(.001, expansion),) * 3
            spark.rotation_euler.y = .45 * (t - .5)
            key(spark, frame, ("scale", "rotation_euler"))
        key(mouth, frame, ("rotation_euler", "scale"))
        smile.hide_render = name == "speak"
        speaking.hide_render = name != "speak"
        speaking.scale.z = .029 + .047 * abs(mouth_motion)
        key(speaking, frame, ("scale",))


def animate_coin(coin, count):
    for frame in range(1, count + 1):
        t = (frame - 1) / (count - 1)
        land = 1 - (1 - t) ** 3
        coin.rotation_euler = (.13 + .18 * math.sin(math.pi * t), .06, math.tau * land - .14)
        coin.location.z = 1.19 + .36 * math.sin(math.pi * t) * (1 - .3 * t)
        key(coin, frame, ("rotation_euler", "location"))


def encode(frames, asset, count, still_only):
    args = ["ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-y"]
    if not still_only:
        subprocess.run([*args, "-framerate", "20", "-i", str(frames / "frame-%04d.png"),
                        "-c:v", "libwebp_anim", "-lossless", "0", "-quality", "78",
                        "-compression_level", "5", "-loop", "1", str(asset.with_suffix(".webp"))], check=True)
    subprocess.run([*args, "-i", str(frames / f"frame-{count:04d}.png"), "-c:v", "libwebp",
                    "-quality", "89", str(asset.with_name(asset.name + "-still.webp"))], check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--work", type=Path, required=True)
    parser.add_argument("--assets", type=Path, required=True)
    parser.add_argument("--clips", nargs="+", choices=CLIPS, default=list(CLIPS))
    parser.add_argument("--still-only", action="store_true")
    options = parser.parse_args(sys.argv[sys.argv.index("--") + 1:])
    options.assets.mkdir(parents=True, exist_ok=True)
    for name in options.clips:
        frames = (options.work / name).resolve()
        frames.mkdir(parents=True, exist_ok=True)
        count = CLIPS[name]
        rig = build_scene()
        if name == "reward":
            for obj in rig[0].children_recursive:
                obj.hide_render = True
            animate_coin(make_coin(), count)
        else:
            animate_hand(name, count, rig)
        scene = bpy.context.scene
        scene.frame_start, scene.frame_end = 1, count
        scene.render.filepath = str(frames / "frame-")
        scene.frame_set(count)
        bpy.ops.wm.save_as_mainfile(filepath=str(frames / f"{name}.blend"))
        if options.still_only:
            scene.render.filepath = str(frames / f"frame-{count:04d}.png")
            bpy.ops.render.render(write_still=True)
        else:
            bpy.ops.render.render(animation=True)
        encode(frames, (options.assets / name).resolve(), count, options.still_only)


if __name__ == "__main__":
    main()
