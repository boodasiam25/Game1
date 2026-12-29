extends Node3D

func _ready():
    create_environment()
    create_street()
    create_buildings()
    create_cart()
    create_player()
    create_customers()
    create_camera()
    print("Fol Masry 3D - Real Models Loaded")

func material(color: Color) -> StandardMaterial3D:
    var m = StandardMaterial3D.new()
    m.albedo_color = color
    m.roughness = 0.9
    return m

func box(parent: Node3D, n: String, size: Vector3, pos: Vector3, color: Color):
    var obj = MeshInstance3D.new()
    obj.name = n
    var mesh = BoxMesh.new()
    mesh.size = size
    obj.mesh = mesh
    obj.position = pos
    obj.material_override = material(color)
    parent.add_child(obj)
    return obj

func cylinder(parent: Node3D, n: String, radius: float, height: float, pos: Vector3, color: Color):
    var obj = MeshInstance3D.new()
    obj.name = n
    var mesh = CylinderMesh.new()
    mesh.top_radius = radius
    mesh.bottom_radius = radius
    mesh.height = height
    obj.mesh = mesh
    obj.position = pos
    obj.material_override = material(color)
    parent.add_child(obj)
    return obj

func sphere(parent: Node3D, n: String, radius: float, pos: Vector3, color: Color):
    var obj = MeshInstance3D.new()
    obj.name = n
    var mesh = SphereMesh.new()
    mesh.radius = radius
    mesh.height = radius * 2.0
    obj.mesh = mesh
    obj.position = pos
    obj.material_override = material(color)
    parent.add_child(obj)
    return obj

func load_model(path: String, parent: Node3D, model_name: String) -> Node3D:
    if not ResourceLoader.exists(path):
        push_warning("Model not found: " + path)
        return null

    var packed = load(path) as PackedScene
    if packed == null:
        push_warning("Could not load model: " + path)
        return null

    var instance = packed.instantiate() as Node3D
    if instance == null:
        push_warning("Model root is not Node3D: " + path)
        return null

    instance.name = model_name
    parent.add_child(instance)
    return instance

func create_environment():
    var world = WorldEnvironment.new()
    var env = Environment.new()
    env.background_mode = Environment.BG_SKY

    var sky = Sky.new()
    var sky_mat = ProceduralSkyMaterial.new()
    sky_mat.sky_top_color = Color(0.18, 0.38, 0.65)
    sky_mat.sky_horizon_color = Color(0.85, 0.68, 0.48)
    sky_mat.ground_bottom_color = Color(0.35, 0.25, 0.17)
    sky_mat.ground_horizon_color = Color(0.75, 0.57, 0.38)

    sky.sky_material = sky_mat
    env.sky = sky
    env.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
    env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    world.environment = env
    add_child(world)

    var sun = DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -30, 0)
    sun.light_energy = 1.25
    sun.shadow_enabled = true
    add_child(sun)

func create_street():
    box(self, "Desert Ground", Vector3(30, 0.2, 45), Vector3(0, -0.25, -7), Color(0.69, 0.52, 0.34))
    box(self, "Asphalt Road", Vector3(11, 0.12, 45), Vector3(0, -0.12, -7), Color(0.19, 0.20, 0.21))
    box(self, "Left Sidewalk", Vector3(2.5, 0.25, 45), Vector3(-6.7, 0, -7), Color(0.75, 0.64, 0.49))
    box(self, "Right Sidewalk", Vector3(2.5, 0.25, 45), Vector3(6.7, 0, -7), Color(0.75, 0.64, 0.49))

    for z in range(-25, 15, 5):
        box(self, "Road Marking", Vector3(0.12, 0.015, 2.2), Vector3(0, -0.045, z), Color(0.85, 0.78, 0.58))

func create_buildings():
    for i in range(4):
        var z = -18.0 + i * 8.0

        for side in [-1, 1]:
            var house = load_model(
                "res://assets/models/mudbrick_house.glb",
                self,
                "Mudbrick House " + str(i) + " " + str(side)
            )

            if house != null:
                house.position = Vector3(side * 9.5, 0, z)
                house.scale = Vector3(0.85, 0.85, 0.85)

                if side == 1:
                    house.rotation_degrees.y = 180
            else:
                var h = 5.5 + float(i % 2)
                box(
                    self,
                    "Fallback House",
                    Vector3(4.5, h, 5.5),
                    Vector3(side * 9, h / 2.0, z),
                    Color(0.72, 0.53, 0.36)
                )

func create_cart():
    var cart = Node3D.new()
    cart.name = "Egyptian Ful Cart"
    add_child(cart)
    cart.position = Vector3(0, 0, 0.3)

    var model = load_model(
        "res://assets/models/food_cart.glb",
        cart,
        "Real Street Food Cart"
    )

    if model != null:
        model.scale = Vector3(0.8, 0.8, 0.8)
    else:
        box(cart, "Cart Base", Vector3(2.7, 0.25, 1.35), Vector3(0, 0.85, 0), Color(0.35, 0.18, 0.09))
        box(cart, "Cart Front", Vector3(2.7, 0.8, 0.12), Vector3(0, 1.25, -0.62), Color(0.72, 0.19, 0.10))
        box(cart, "Cart Counter", Vector3(2.9, 0.13, 1.5), Vector3(0, 1.72, 0), Color(0.82, 0.72, 0.54))

        for x in [-1.15, 1.15]:
            var wheel = cylinder(cart, "Cart Wheel", 0.36, 0.18, Vector3(x, 0.48, 0.35), Color(0.10, 0.10, 0.10))
            wheel.rotation_degrees.z = 90

    for x in [-0.8, 0, 0.8]:
        cylinder(cart, "Ful Pot", 0.34, 0.48, Vector3(x, 2.02, -0.05), Color(0.55, 0.57, 0.58))
        cylinder(cart, "Pot Lid", 0.35, 0.07, Vector3(x, 2.30, -0.05), Color(0.75, 0.76, 0.72))

    box(cart, "Cart Sign", Vector3(1.8, 0.45, 0.12), Vector3(0, 2.65, -0.58), Color(0.12, 0.40, 0.20))

    var sign = Label3D.new()
    sign.text = "فول مصري"
    sign.font_size = 64
    sign.position = Vector3(0, 2.65, -0.50)
    sign.modulate = Color(1, 0.9, 0.55)
    sign.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    cart.add_child(sign)

func create_person(n: String, pos: Vector3, shirt: Color, pants: Color):
    var person = Node3D.new()
    person.name = n
    person.position = pos
    add_child(person)

    var body = MeshInstance3D.new()
    var body_mesh = CapsuleMesh.new()
    body_mesh.radius = 0.34
    body_mesh.height = 1.45
    body.mesh = body_mesh
    body.position.y = 1.15
    body.material_override = material(shirt)
    person.add_child(body)

    sphere(person, "Head", 0.27, Vector3(0, 2.05, 0), Color(0.65, 0.43, 0.29))
    box(person, "Legs", Vector3(0.55, 0.55, 0.4), Vector3(0, 0.35, 0), pants)

    return person

func create_player():
    create_person("Player Vendor", Vector3(0, 0, 2.6), Color(0.15, 0.35, 0.65), Color(0.20, 0.19, 0.17))

func create_customers():
    create_person("Customer 1", Vector3(-2.5, 0, -2.2), Color(0.65, 0.22, 0.12), Color(0.25, 0.22, 0.18))
    create_person("Customer 2", Vector3(2.5, 0, -2.5), Color(0.20, 0.45, 0.25), Color(0.25, 0.22, 0.18))
    create_person("Customer 3", Vector3(0, 0, -4.5), Color(0.75, 0.55, 0.18), Color(0.18, 0.18, 0.18))

func create_camera():
    var camera = Camera3D.new()
    camera.name = "Gameplay Camera"
    camera.position = Vector3(0, 5.2, 9.5)
    camera.rotation_degrees = Vector3(-19, 0, 0)
    camera.fov = 55
    add_child(camera)
    camera.look_at(Vector3(0, 1.1, -0.8), Vector3.UP)
    camera.current = true
