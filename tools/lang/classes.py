# -*- coding: utf-8 -*-
# Class + skill + stat texts. (key) -> (thai, english)
T = {}

def add(k, th, en):
    assert k not in T, "duplicate key " + k
    T[k] = (th, en)

# ---------------------------------------------------------------- stats
add("stat.str", "พละกำลัง (STR)", "Strength (STR)")
add("stat.agi", "ความคล่องตัว (AGI)", "Agility (AGI)")
add("stat.vit", "ความทนทาน (VIT)", "Vitality (VIT)")
add("stat.int", "พลังเวท (INT)", "Intellect (INT)")
add("stat.wis", "ปัญญา (WIS)", "Wisdom (WIS)")
add("stat.dex", "ความแม่นยำ (DEX)", "Dexterity (DEX)")

# ---------------------------------------------------------------- classes
add("class.novice.name", "นักผจญภัยฝึกหัด", "Novice Adventurer")
add("class.novice.title", "ผ้าขาว · สมดุลทุกด้าน", "Blank slate · balanced")
add("class.novice.desc",
    "อาชีพพื้นฐานที่เปรียบเสมือนผ้าขาว สามารถเรียนรู้ทักษะจากสายอาชีพอื่นได้หลากหลายและเติบโตไปได้ทุกทิศทางตามประสบการณ์ที่พบเจอ",
    "The basic class, a blank slate. It can learn from every path and grow in any direction with experience.")
add("class.novice.focus", "สมดุลทุกด้าน (STR / AGI / INT อยู่ในระดับปานกลางทั้งหมด)",
    "Balanced in everything (STR / AGI / INT all average).")

add("class.mage.name", "จอมเวทฝึกหัด", "Apprentice Mage")
add("class.mage.title", "เวทระยะไกล · ร่างกายเปราะบาง", "Ranged magic · fragile body")
add("class.mage.desc",
    "ผู้เริ่มต้นศึกษาศาสตร์แห่งมานาและธาตุธรรมชาติ เน้นการโจมตีระยะไกลและการควบคุมพื้นที่ แต่ร่างกายเปราะบางจึงต้องอาศัยการรักษาระยะห่าง",
    "A beginner of mana and the natural elements. Strong at range and area control, but frail, so it must keep its distance.")
add("class.mage.focus", "พลังเวทสูงมาก (INT / WIS สูง) แต่พลังชีวิตต่ำ (HP ต่ำ)",
    "Very high magic power (high INT / WIS) but low health (low HP).")

add("class.rogue.name", "นักย่องเบา / โจรฝึกหัด", "Rogue / Street Thief")
add("class.rogue.title", "ความเร็ว · ลอบเร้น · โจมตีจุดตาย", "Speed · stealth · weak-point strikes")
add("class.rogue.desc",
    "ผู้เชี่ยวชาญด้านความเร็ว การลอบเร้น และการโจมตีจุดตาย เหมาะกับการสอดแนมและชิงความได้เปรียบก่อนศัตรูจะรู้ตัว",
    "A master of speed, stealth and precise strikes. Ideal for scouting and taking the advantage before the enemy notices.")
add("class.rogue.focus", "ความคล่องตัวและความเร็วสูงสุด (AGI / DEX สูง)",
    "Top agility and speed (high AGI / DEX).")

add("class.warrior.name", "นักรบแนวหน้า", "Vanguard Warrior")
add("class.warrior.title", "ปะทะระยะประชิด · โล่มนุษย์", "Melee · living shield")
add("class.warrior.desc",
    "ผู้เชี่ยวชาญการต่อสู้ระยะประชิดและการใช้อาวุธหนัก ทำหน้าที่เป็นโล่มนุษย์ปกป้องเพื่อนร่วมทีมและบุกทะลวงแนวรับของศัตรู",
    "A master of close combat and heavy weapons. A living shield for the team that breaks through the enemy line.")
add("class.warrior.focus", "พละกำลังและพลังป้องกันสูง (STR / VIT สูง)",
    "High strength and defence (high STR / VIT).")

add("class.acolyte.name", "นักบวชผู้เยียวยา", "Acolyte / Novice Cleric")
add("class.acolyte.title", "รักษา · ล้างสถานะ · สนับสนุนปาร์ตี้", "Heal · cleanse · support the party")
add("class.acolyte.desc",
    "ผู้รับใช้พลังศักดิ์สิทธิ์หรือธรรมชาติ ทำหน้าที่ฟื้นฟูบาดแผล ลบล้างสถานะผิดปกติ และสนับสนุนพลังใจให้ปาร์ตี้",
    "A servant of holy or natural power who heals wounds, cleanses ailments and lifts the spirit of the party.")
add("class.acolyte.focus", "พลังฟื้นฟูและค่าต้านทานเวทมนตร์สูง (WIS / SPI สูง)",
    "High restoration power and magic resistance (high WIS / SPI).")

add("class.samurai.name", "ซามูไร / นักดาบแห่งแดนตะวันออก", "Samurai / Blademaster")
add("class.samurai.title", "ชิงจังหวะ · ปัดป้อง · คริติคอล", "Timing · parry · critical strikes")
add("class.samurai.desc",
    "นักรบผู้ยึดมั่นในวิถีแห่งดาบและความเร็ว เน้นการชิงจังหวะสวนกลับ การฟันที่เฉียบคมแม่นยำ และการปลดปล่อยพลังจิตวิญญาณผ่านคมดาบคาตานะ (Katana)",
    "A warrior devoted to the way of the sword and speed. Counter-attacks, sharp precise cuts and spirit power released through a katana.")
add("class.samurai.focus",
    "ความคล่องตัวและความแม่นยำสูงมาก (AGI / DEX สูง) คริติคอลรุนแรง (CRIT DMG สูง) แต่ป้องกันกายภาพปานกลาง เน้นปัดป้องมากกว่ายืนรับ",
    "Very high agility and accuracy (AGI / DEX), strong critical damage (CRIT DMG) but only average physical defence - parry rather than tank.")

# ---------------------------------------------------------------- skills: (name_th, name_en, desc_th, desc_en, how_th, how_en)
S = {
 "quick_learner": ("การปรับตัวไว", "Quick Learner",
    "ได้รับค่าประสบการณ์และความชำนาญในการใช้อาวุธทุกชนิดเร็วกว่าปกติ",
    "Gains experience and weapon proficiency faster than normal.",
    "ได้ Class EXP เพิ่ม 25% และ XP ปกติเพิ่ม 15% พร้อมความชำนาญอาวุธ: ดาเมจอาวุธทุกชนิดเพิ่มขึ้นเล็กน้อยตามขั้น (+2% ต่อขั้น)",
    "+25% Class EXP and +15% vanilla XP, plus weapon proficiency: a small damage bonus with every weapon that grows with your tier (+2% per tier)."),
 "basic_slash": ("ฟันพื้นฐาน", "Basic Slash",
    "การโจมตีด้วยอาวุธระยะประชิดที่แม่นยำและใช้พลังงานน้อย",
    "A precise melee attack that costs very little.",
    "ฟันเป็นพัดด้านหน้าระยะ 3 บล็อก ดาเมจตามอาวุธที่ถือ คูลดาวน์สั้น ไม่ใช้พลังงานใด ๆ",
    "A cone slash 3 blocks ahead using your held weapon's damage. Short cooldown, no energy cost."),
 "first_aid": ("ปฐมพยาบาลเบื้องต้น", "First Aid",
    "ใช้สมุนไพรหรือผ้าพันแผลฟื้นฟูบาดแผลเล็กน้อยและหยุดเลือดไหลได้",
    "Uses herbs or bandages to restore minor wounds and stop bleeding.",
    "ฟื้นฟูพลังชีวิตเล็กน้อย หยุดสถานะเลือดไหลและพิษ และให้ฟื้นฟูต่อเนื่องสั้น ๆ",
    "Restores a little health, stops Bleed and Poison and grants a short regeneration."),
 "inspect": ("ตรวจสอบ", "Inspect",
    "ประเมินระดับความอันตรายของมอนสเตอร์หรือตรวจสอบไอเทมเบื้องต้น",
    "Appraises how dangerous a monster is, or examines an item.",
    "มองที่มอนสเตอร์ในระยะ 20 บล็อกเพื่อดูพลังชีวิต ระดับอันตราย และคุณสมบัติ ถ้าไม่ได้มองใคร จะตรวจสอบไอเทมในมือแทน",
    "Look at a monster within 20 blocks to see its health, threat level and traits. If nothing is targeted it examines the held item."),

 "mana_sense": ("สัมผัสแห่งมานา", "Mana Sense",
    "รับรู้ถึงกระแสพลังเวทมนตร์ กับดักเวท หรือสิ่งมีชีวิตที่มีพลังเวทในระยะใกล้",
    "Senses magical currents, magic traps and magical creatures nearby.",
    "สิ่งมีชีวิตเวทมนตร์ในระยะ 14 บล็อก (แม่มด เอนเดอร์แมน เบลซ ฯลฯ) จะมีเส้นเรืองแสงเห็นทะลุกำแพง และมีข้อความเตือนเมื่อเข้าใกล้",
    "Magical creatures within 14 blocks (witches, endermen, blazes...) are outlined through walls and you get a warning when they come near."),
 "firebolt": ("ลูกบอลไฟขนาดเล็ก", "Firebolt",
    "ยิงกระสุนเพลิงขนาดเล็กใส่เป้าหมายเดี่ยว สร้างความเสียหายธาตุไฟ",
    "Fires a small fire bolt at a single target, dealing fire damage.",
    "ลูกไฟพุ่งตรงไกล 28 บล็อก ความเสียหายเวทขึ้นกับค่า INT ทำให้เป้าหมายติดไฟ 3 วินาที (ศัตรูกันไฟได้รับน้อยลง)",
    "A bolt flying up to 28 blocks. Magic damage scaled by INT and sets the target on fire for 3 s (fire-immune foes take less)."),
 "mana_shield": ("โล่มานา", "Mana Shield",
    "สร้างม่านพลังเวทมนตร์บางๆ รอบตัวเพื่อดูดซับความเสียหายแทนพลังชีวิตชั่วคราว",
    "Creates a thin veil of magic that absorbs damage instead of your health for a while.",
    "ได้หัวใจสีทอง (Absorption) ดูดซับความเสียหาย 15 วินาที ไม่มีระบบมานา ใช้คูลดาวน์อย่างเดียว",
    "Grants golden absorption hearts for 15 s. There is no mana system - only a cooldown."),
 "luminescence": ("แสงสว่างนำทาง", "Luminescence",
    "เสกลูกบอลแสงลอยตามตัวเพื่อส่องสว่างในที่มืด",
    "Conjures a ball of light that floats beside you to light up the dark.",
    "ลูกแสงลอยตามไหล่ 2 นาที และได้ Night Vision (เพื่อนในปาร์ตี้ที่อยู่ใกล้ก็ได้ด้วย)",
    "A light orb follows your shoulder for 2 minutes and you gain Night Vision (nearby party members too)."),

 "silent_step": ("ฝีเท้าไร้เสียง", "Silent Step",
    "ลดเสียงฝีเท้าและการสั่นสะเทือนขณะเคลื่อนที่ ทำให้ศัตรูตรวจจับได้ยากขึ้นในที่มืดหรือมุมอับ",
    "Muffles footsteps and vibrations so enemies find you harder to detect in the dark or in corners.",
    "ฝีเท้าเงียบลง ไม่ทำให้เซนเซอร์สั่นสะเทือนทำงาน และมอนสเตอร์มองเห็นได้ใกล้ลง โดยเฉพาะตอนย่อตัวหรือยืนในที่มืด",
    "Quiet footsteps, no vibrations for sculk sensors and monsters notice you from closer, especially when sneaking or standing in the dark."),
 "backstab": ("แทงข้างหลัง", "Backstab",
    "สร้างความเสียหายรุนแรงพิเศษเมื่อโจมตีศัตรูจากด้านหลังหรือขณะที่ศัตรูไม่ทันตั้งตัว",
    "Deals massive extra damage when hitting an enemy from behind or while it is unaware.",
    "พุ่งเข้าแทงเป้าหมายตรงหน้า ดาเมจ x3 ถ้าอยู่ด้านหลังหรือศัตรูยังไม่เห็นคุณ (x1.2 ถ้าไม่เข้าเงื่อนไข) และมีโอกาสทำให้เลือดไหล",
    "Lunges at the target in front. x3 damage from behind or when the enemy has not noticed you (x1.2 otherwise) and may cause Bleed."),
 "lockpicking": ("สะเดาะกลอน", "Lockpicking",
    "ใช้เครื่องมือเปิดหีบสมบัติหรือประตูที่ล็อกอยู่โดยไม่ต้องใช้กุญแจ",
    "Uses tools to open locked chests or doors without a key.",
    "มองที่บล็อกในระยะ 5 บล็อก: ปลดล็อกภาชนะที่ถูกล็อกด้วยกุญแจ และเปิด/ปิดประตูเหล็กหรือช่องประตูเหล็กโดยไม่ต้องใช้เรดสโตน",
    "Look at a block within 5 blocks: unlocks key-locked containers and opens/closes iron doors and iron trapdoors without redstone."),
 "smoke_bomb": ("ระเบิดควัน", "Smoke Bomb",
    "ปาระเบิดควันลงพื้นเพื่อบดบังทัศนวิสัยของศัตรูและใช้หลบหนี",
    "Throws a smoke bomb on the ground to block enemy vision and escape.",
    "เกิดกลุ่มควันรัศมี 4 บล็อก 7 วินาที ศัตรูในควันตาบอดและเสียเป้าหมาย คุณและเพื่อนในควันได้ล่องหนและเร็วขึ้นเล็กน้อย",
    "A smoke cloud (radius 4, 7 s). Enemies inside are blinded and lose their target; you and allies inside turn invisible and a bit faster."),

 "fighting_spirit": ("จิตวิญญาณนักสู้", "Fighting Spirit",
    "ยิ่งพลังชีวิตลดลง พลังโจมตีและความทนทานต่อความเจ็บปวดจะยิ่งเพิ่มขึ้นเล็กน้อย",
    "The lower your health, the more attack power and pain tolerance you slightly gain.",
    "เมื่อพลังชีวิตต่ำกว่า 60% ดาเมจที่ทำเพิ่มสูงสุด +20% และดาเมจที่ได้รับลดสูงสุด 15% (ที่ 10% HP)",
    "Below 60% health you deal up to +20% damage and take up to 15% less (at 10% HP)."),
 "shield_bash": ("กระแทกโล่", "Shield Bash",
    "ใช้โล่พุ่งกระแทกศัตรูอย่างแรง ทำให้ศัตรูเสียจังหวะและมึนงงชั่วขณะ",
    "Rushes forward and slams the enemy with a shield, throwing it off balance and stunning it briefly.",
    "พุ่งไปข้างหน้า 4 บล็อก ชนศัตรูแรก ๆ ที่ขวางทางให้เสียหาย ถีบถอยหลัง และมึนงง (ช้ามาก) 1.5 วินาที ถือโล่จะแรงขึ้นและมึนนานขึ้น",
    "Dashes 4 blocks, hits enemies in the way, knocks them back and stuns them (heavy slow) for 1.5 s. Holding a shield adds damage and stun time."),
 "war_cry": ("คำรามข่มขวัญ", "War Cry",
    "ส่งเสียงคำรามเพื่อดึงดูดความสนใจของศัตรูให้หันมาโจมตีตนเองแทนเพื่อนร่วมทีม",
    "Roars to draw enemy attention onto you instead of your teammates.",
    "มอนสเตอร์ในระยะ 12 บล็อกหันมาเล็งคุณเป็นเวลา 6 วินาที และคุณได้ Resistance I ชั่วคราว",
    "Monsters within 12 blocks target you for 6 s and you gain Resistance I for a short time."),
 "heavy_cleave": ("ฟาดฟันเต็มกำลัง", "Heavy Cleave",
    "รวบรวมพละกำลังฟาดอาวุธลงมาอย่างรุนแรง สามารถทำลายเกราะหรือโล่ของศัตรูได้",
    "Gathers all your strength for a crushing blow that can break the enemy's armor or shield.",
    "รวบรวมแรงครู่หนึ่งแล้วฟาดพัดด้านหน้าระยะ 3.5 บล็อก ดาเมจสูง ทำลายความทนทานเกราะ และทำให้โล่ใช้ไม่ได้ 5 วินาที",
    "A short wind-up, then a heavy cone smash 3.5 blocks ahead. High damage, wears down armor durability and disables shields for 5 s."),

 "divine_grace": ("พรคุ้มครองกาย", "Divine Grace",
    "ต้านทานคำสาป พิษ และเวทมนตร์สายความมืดได้ดีกว่าคนทั่วไป",
    "Resists curses, poison and dark magic better than most.",
    "มีโอกาส 30% (+5% ต่อขั้น สูงสุด 50%) ที่จะไม่ติดพิษ Wither Darkness โชคร้าย และอาการขุดช้า และลดดาเมจเวทตามค่า WIS (สูงสุด 25%)",
    "30% chance (+5% per tier, up to 50%) to shrug off Poison, Wither, Darkness, Bad Luck and Mining Fatigue, and takes less magic damage based on WIS (up to 25%)."),
 "minor_heal": ("แสงแห่งการรักษา", "Minor Heal",
    "ร่ายเวทมนตร์สีทองอ่อนโยนเพื่อสมานบาดแผลและฟื้นฟูพลังชีวิตให้เป้าหมาย",
    "Casts a gentle golden spell that mends wounds and restores a target's health.",
    "รักษาผู้เล่นหรือสัตว์เลี้ยง/ชาวบ้านที่คุณมองอยู่ภายใน 20 บล็อก ถ้าไม่ได้มองใครจะรักษาตัวเอง ปริมาณตามค่า WIS",
    "Heals the player, pet or villager you look at within 20 blocks, or yourself if you look at nobody. Amount scales with WIS."),
 "purify": ("ชำระล้าง", "Purify",
    "ขจัดพิษ อาการมึนงง หรือคำสาปประดับต่ำออกจากร่างกาย",
    "Removes poison, dizziness and low-level curses.",
    "ล้างสถานะผิดปกติ (พิษ มึนงง อ่อนแรง ตาบอด เลือดไหล ฯลฯ) ให้ตัวเองและเพื่อนในปาร์ตี้ในระยะ 8 บล็อก",
    "Cleanses ailments (poison, nausea, weakness, blindness, bleeding...) from yourself and party members within 8 blocks."),
 "blessing": ("อวยพร", "Blessing",
    "เพิ่มขวัญกำลังใจและความแม่นยำในการต่อสู้ให้เพื่อนร่วมทีมชั่วคราว",
    "Raises morale and fighting accuracy of your teammates for a while.",
    "ตัวคุณและเพื่อนในปาร์ตี้ในระยะ 10 บล็อกได้บัฟอวยพร 45 วินาที: โอกาสคริติคอลเพิ่ม ความเร็วโจมตีและโชคเพิ่มเล็กน้อย",
    "You and party members within 10 blocks gain Blessing for 45 s: higher critical chance and slightly better attack speed and luck."),

 "meikyo_shisui": ("จิตใจดั่งน้ำนิ่ง", "Mind Like Still Water (Meikyo Shisui)",
    "ยิ่งอยู่ในสถานการณ์คับขันหรือเมื่อไม่ขยับตัวก่อนออกท่า อัตราการหลบหลีกและการโจมตีติดคริติคอลจะเพิ่มขึ้นอย่างมาก",
    "In tight situations, or when standing still before a move, your dodge rate and critical chance rise greatly.",
    "ยืนนิ่งเกิน 1 วินาที: หลบหลีก +15% และคริติคอล +25% · พลังชีวิตต่ำกว่า 40%: หลบหลีก +10% และคริติคอล +15% (ซ้อนกันได้ หลบสูงสุด 50%)",
    "Standing still for over 1 s: +15% dodge and +25% critical chance. Health below 40%: +10% dodge and +15% critical chance. Both stack (dodge is capped at 50%)."),
 "way_of_the_blade": ("วิถีแห่งคมดาบ", "Way of the Blade",
    "เมื่อถือดาบคาตานะ ความเร็วในการโจมตีและการชักดาบจะเพิ่มขึ้น พร้อมเจาะทะลุเกราะของศัตรูได้ส่วนหนึ่ง",
    "While holding a katana your attack and draw speed rise and you pierce part of the enemy's armor.",
    "ถือคาตานะ/ทาจิ: ความเร็วโจมตี +12% และเจาะเกราะ 25% (ไม่ทำงานถ้าไม่ได้ถือดาบประเภทคาตานะ)",
    "Holding a katana/tachi: +12% attack speed and 25% armor penetration (inactive without a katana-type sword)."),
 "bushido_spirit": ("เกียรติยศนักรบ", "Bushido Spirit",
    "ต้านทานสถานะ \"หวาดกลัว\" (Fear) และ \"สับสน\" (Confusion) ได้อย่างสมบูรณ์ และได้รับบัฟพลังโจมตีเพิ่มขึ้นเมื่อต้องสู้กับศัตรูที่แข็งแกร่งกว่า",
    "Fully resists Fear and Confusion, and gains an attack buff when fighting stronger enemies.",
    "ไม่ติด Nausea / Darkness และสถานะกลัว/สับสนจากม็อดอื่น ดาเมจ +10% ต่อศัตรูที่พลังชีวิตมากกว่าคุณ 1.5 เท่า (+15% ต่อบอส)",
    "Immune to Nausea / Darkness and fear/confusion effects from other mods. +10% damage against foes with 1.5x your health (+15% against bosses)."),
 "iaijutsu": ("อิไอ: ชักดาบผ่าสายลม", "Iaijutsu: Gale Draw",
    "เก็บดาบเข้าฝักเพื่อตั้งสมาธิชั่วครู่ ก่อนจะพุ่งตัวไปข้างหน้าด้วยความเร็วสูงและชักดาบฟันศัตรูในพริบตา สร้างความเสียหายกายภาพรุนแรงและมีโอกาสทำให้ศัตรูติดสถานะเลือดไหล",
    "Sheathes the blade for a moment of focus, then dashes forward at high speed and draws to cut enemies instantly. Heavy physical damage with a chance to cause Bleed.",
    "ตั้งสมาธิ 0.4 วินาที แล้วพุ่งไกลสุด 8 บล็อก ฟันทุกศัตรูในเส้นทาง ดาเมจสูง โอกาสเลือดไหล 35%",
    "0.4 s of focus, then a dash up to 8 blocks that cuts every enemy on the path. High damage, 35% chance of Bleed."),
 "parry": ("ปัดป้องสวนกลับ", "Deflect & Counter",
    "ยกดาบขึ้นตั้งรับในเสี้ยววินาทีที่ศัตรูโจมตี หากปัดป้องได้ตรงจังหวะจะไร้ความเสียหาย ทำให้ศัตรูเสียหลัก (Stagger) และฟันสวนกลับทันทีด้วยความแรง 2 เท่า",
    "Raises the sword in the split second an enemy attacks. A well-timed parry takes no damage, staggers the enemy and instantly counter-attacks with double power.",
    "ตั้งท่า 0.7 วินาที การโจมตีจากด้านหน้าในช่วงนั้นจะถูกปัด (ไม่เสียเลือด) ศัตรูเซและถูกฟันสวนกลับ 200% ถ้าปัดสำเร็จ คูลดาวน์ลดลงครึ่งหนึ่ง",
    "0.7 s stance: attacks from the front are parried (no damage), the attacker is staggered and hit back for 200%. A successful parry halves the cooldown."),
 "crescent_moon": ("เพลงดาบพระจันทร์เสี้ยว", "Crescent Moon Slash",
    "ตวัดดาบปล่อยคลื่นพลังปราณรูปพระจันทร์เสี้ยวออกไปโจมตีศัตรูในระยะกลางเป็นแนวขวาง สามารถโจมตีศัตรูหลายตัวพร้อมกันได้",
    "Flicks the sword to release a crescent wave of spirit energy across the middle range, hitting several enemies at once.",
    "คลื่นดาบกว้าง 3.5 บล็อก พุ่งไกล 14 บล็อก ทะลุศัตรูได้ไม่จำกัดจำนวน",
    "A wave 3.5 blocks wide flying 14 blocks, piercing any number of enemies."),
 "falling_blossoms": ("ท่าไม้ตาย: ร่ายรำบุปผาร่วงโรย", "Ultimate: Falling Cherry Blossoms",
    "ปลดปล่อยพลังจิตวิญญาณสูงสุด ฟาดฟันศัตรูเป้าหมายเดี่ยวอย่างต่อเนื่องด้วยความเร็วเหนือมนุษย์จนเกิดเป็นภาพติดตาคล้ายกลีบซากุระร่วงหล่น ปิดท้ายด้วยการฟันสะบั้นที่สร้างความเสียหายคริติคอลแน่นอน 100%",
    "Unleashes the full spirit power, cutting a single target again and again at superhuman speed until the afterimages look like falling sakura petals, finishing with a slash that is a guaranteed 100% critical hit.",
    "ล็อกเป้าหมายไม่เกิน 14 บล็อก ฟัน 8 ครั้งรอบตัวมันภายใน 1.2 วินาที (คุณอมตะระหว่างร่ายท่า) แล้วปิดท้ายด้วยคริติคอลแน่นอน ปลดล็อกที่เลเวล 12",
    "Locks onto a target within 14 blocks and cuts 8 times around it in 1.2 s (you are invulnerable during the move), then a guaranteed critical finisher. Unlocks at level 12."),
}
for sid, (nth, nen, dth, den, hth, hen) in S.items():
    add("skill.%s.name" % sid, nth, nen)
    add("skill.%s.desc" % sid, dth, den)
    add("skill.%s.how" % sid, hth, hen)
