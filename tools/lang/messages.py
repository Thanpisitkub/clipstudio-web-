# -*- coding: utf-8 -*-
# Messages the server sends to players (chat / action bar), threat levels and traits. key -> (thai, english)
T = {}

def add(k, th, en):
    assert k not in T, "duplicate key " + k
    T[k] = (th, en)

# ---------------------------------------------------------------- skills (generic)
add("msg.skill.no_class", "คุณยังไม่ได้เลือกอาชีพ กด O หรือพิมพ์ /class", "You have not chosen a class yet. Press O or type /class.")
add("msg.skill.locked", "{0} ปลดล็อกที่เลเวล {1}", "{0} unlocks at level {1}.")
add("msg.skill.cooldown", "{0} ยังไม่พร้อม (เหลือ {1} วินาที)", "{0} is not ready ({1} s left).")
add("msg.skill.no_target", "ไม่มีเป้าหมายในระยะ", "No target in range.")
add("msg.skill.nothing_to_heal", "ไม่มีอะไรให้รักษา", "Nothing to heal.")
add("msg.skill.nothing_to_cleanse", "ไม่มีสถานะเลวร้ายให้ชำระล้าง", "Nothing to cleanse.")
add("msg.skill.unlocked", "ปลดล็อกสกิลใหม่: {0}", "New skill unlocked: {0}")

# ---------------------------------------------------------------- inspect
add("msg.inspect.mob", "{0} · HP {1}/{2} · เกราะ {3} · พลังโจมตี {4} · อันตราย: {5} · ลักษณะ: {6}",
    "{0} · HP {1}/{2} · Armor {3} · Attack {4} · Threat: {5} · Traits: {6}")
add("msg.inspect.item", "{0} · ดาเมจ {1} · ความทนทาน {2} · เอนชานต์ {3}",
    "{0} · Damage {1} · Durability {2} · Enchantments {3}")
add("msg.inspect.nothing", "ไม่มีอะไรให้ตรวจสอบ — เล็งไปที่สิ่งมีชีวิต หรือถือไอเทมไว้ในมือ",
    "Nothing to inspect — aim at a creature or hold an item.")
add("threat.0", "ไม่มีพิษภัย", "Harmless")
add("threat.1", "ต่ำ", "Low")
add("threat.2", "ปานกลาง", "Medium")
add("threat.3", "สูง", "High")
add("threat.4", "ถึงตาย", "Deadly")
add("trait.none", "ไม่มี", "None")
add("trait.undead", "อันเดด", "Undead")
add("trait.arthropod", "ขาปล้อง", "Arthropod")
add("trait.illager", "อิลลาเจอร์", "Illager")
add("trait.water", "สัตว์น้ำ", "Aquatic")
add("trait.fire_immune", "ทนไฟ", "Fire immune")
add("trait.boss", "บอส", "Boss")
add("trait.explosive", "ระเบิดได้", "Explosive")
add("trait.ranged", "โจมตีระยะไกล", "Ranged")
add("trait.tamed", "เชื่อง", "Tamed")
add("trait.player", "ผู้เล่น", "Player")

# ---------------------------------------------------------------- class skills
add("msg.backstab.advantage", "จู่โจมสบโอกาส! ดาเมจ ×{0}", "Backstab! Damage x{0}")
add("msg.lockpick.nothing", "ไม่มีอะไรให้งัดตรงนี้ — เล็งไปที่ประตูเหล็ก ฝาประตูเหล็ก หรือหีบที่ล็อก",
    "Nothing to pick here — aim at an iron door, an iron trapdoor or a locked container.")
add("msg.lockpick.door", "งัดสำเร็จ — เปิดออกแล้ว", "Lock picked — it swings open.")
add("msg.lockpick.opened", "งัดสำเร็จ — ปลดล็อกแล้ว", "Lock picked — it is unlocked.")
add("msg.lockpick.not_locked", "อันนี้ไม่ได้ล็อกอยู่", "That is not locked.")
add("msg.shield.broken", "โล่ของคุณถูกกระแทกจนใช้ไม่ได้ชั่วคราว!", "Your shield was smashed and is disabled for a moment!")
add("msg.heal.received", "{0} รักษาคุณ +{1} HP", "{0} healed you for {1} HP.")
add("msg.purify.received", "{0} ชำระล้างสถานะเลวร้ายให้คุณ", "{0} cleansed your ailments.")
add("msg.blessing.received", "{0} อวยพรคุณ", "{0} blessed you.")
add("msg.sense.warn", "รับรู้ถึงพลังเวท: {0} อยู่ใกล้ๆ!", "You sense magic: {0} is nearby!")
add("msg.parry.ready", "ตั้งท่ารับ...", "Guard up...")
add("msg.parry.success", "ปัดป้องสำเร็จ!", "Parried!")
add("msg.dodge", "หลบได้!", "Dodged!")
add("msg.grace.resist", "พระคุณปกป้องคุณจากคำสาป", "Divine Grace shields you from the curse.")
add("msg.blossoms.start", "ดอกซากุระร่วงโรย!", "Falling Cherry Blossoms!")

# ---------------------------------------------------------------- class and level
add("msg.class.already", "คุณเลือกอาชีพไปแล้ว", "You have already chosen a class.")
add("msg.class.chosen", "คุณเป็น {0} แล้ว! ขอให้โชคดีในการผจญภัย", "You are now {0}! Good luck on your adventure.")
add("msg.class.reset", "อาชีพของคุณถูกรีเซ็ต เลือกอาชีพใหม่ได้เลย", "Your class was reset. Choose a new one.")
add("msg.kit.given", "ได้รับชุดเริ่มต้นของอาชีพแล้ว", "You received your class starter kit.")
add("msg.level.up", "เลเวลอาชีพเพิ่มเป็น {0}!", "Class level up! Level {0}.")
add("msg.level.max", "คุณถึงเลเวลสูงสุดของอาชีพแล้ว", "You reached the maximum class level.")
add("msg.welcome.back", "ยินดีต้อนรับกลับ — {0} เลเวล {1}", "Welcome back — {0}, level {1}.")

# ---------------------------------------------------------------- /fclass feedback
add("msg.cmd.unknown_class", "ไม่รู้จักอาชีพ \"{0}\"", "Unknown class \"{0}\".")
add("msg.cmd.set", "ตั้งอาชีพของ {0} เป็น {1}", "Set the class of {0} to {1}.")
add("msg.cmd.level", "ตั้งเลเวลอาชีพของ {0} เป็น {1}", "Set the class level of {0} to {1}.")
add("msg.cmd.exp", "เพิ่ม EXP อาชีพให้ {0} จำนวน {1}", "Gave {0} class EXP: {1}.")
add("msg.cmd.reset", "รีเซ็ตอาชีพของ {0}", "Reset the class of {0}.")
add("msg.cmd.kit", "แจกชุดเริ่มต้นให้ {0}", "Gave the starter kit to {0}.")
add("msg.cmd.no_class", "{0} ยังไม่มีอาชีพ", "{0} has no class.")
add("msg.cmd.info", "{0}: {1} เลเวล {2} · EXP {3}/{4}", "{0}: {1} level {2} · EXP {3}/{4}")
