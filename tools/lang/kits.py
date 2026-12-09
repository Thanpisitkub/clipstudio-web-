# -*- coding: utf-8 -*-
# Explanations of the starter kits (shown in the class selection window). key -> (thai, english)
T = {}

def add(k, th, en):
    assert k not in T, "duplicate key " + k
    T[k] = (th, en)

add("kit.novice.desc",
    "ดาบหินยาว (Epic Fight) · ชุดหนังสีเบจ · ขนมปัง 8 · คบเพลิง 16\nอาวุธหินระดับเริ่มต้นกับของใช้พื้นฐาน เหมาะกับคนที่ยังลองสไตล์การเล่นอยู่ ไม่เด่นด้านใดด้านหนึ่ง",
    "Stone longsword (Epic Fight) · beige leather outfit · 8 bread · 16 torches\nA starter stone weapon and basic supplies, made for someone still finding a playstyle. Nothing stands out.")
add("kit.mage.desc",
    "คฑาจอมเวทฝึกหัด (Wizards) · ชุดคลุมจอมเวท · ขนมปัง 6 · แอปเปิล 4\nไม่มีอาวุธโจมตีที่ดี พลังจริงอยู่ที่สกิลเวท ชุดผ้าเบาเข้ากับร่างกายที่เปราะบาง",
    "Novice wand (Wizards) · wizard robes · 6 bread · 4 apples\nNo real melee weapon — the power is in the spells. Light cloth fits a fragile body.")
add("kit.rogue.desc",
    "มีดสั้นหิน 2 เล่ม (Epic Fight) · ชุดหนังสีดำ · ธนู + ลูกศร 16 · ขนมปัง 6\nมีดคู่เหมาะกับจู่โจมไวและสบโอกาสจากด้านหลัง ธนูไว้เก็บเป้าหมายจากที่ไกล",
    "Two stone daggers (Epic Fight) · black leather outfit · bow + 16 arrows · 6 bread\nTwin daggers for fast strikes and backstabs, a bow for picking targets from afar.")
add("kit.warrior.desc",
    "หอกหิน (Epic Fight) · โล่ · เกราะโซ่ครบชุด · เนื้อวัวสุก 8\nเกราะและโล่หนาให้ยืนแนวหน้าได้ แต่อาวุธยังเป็นหินจึงไม่โกง",
    "Stone spear (Epic Fight) · shield · full chainmail · 8 cooked beef\nThick armor and a shield to hold the front line, with a stone weapon so it is no cheat.")
add("kit.acolyte.desc",
    "หอกไม้ (Epic Fight) · โล่ · ชุดคลุมสีขาว · ขนมปัง 6 · แครอตทอง 4\nอาวุธอ่อนโดยตั้งใจ เพราะหน้าที่ของอาชีพนี้คือรักษาและเสริมพลังให้ทีม",
    "Wooden spear (Epic Fight) · shield · white robes · 6 bread · 4 golden carrots\nA weak weapon on purpose: this class heals and supports the team.")
add("kit.samurai.desc",
    "ทาจิหิน (Epic Fight) หรือคาตานะ (Simply Swords) · ชุดหนังสีแดงเข้ม · ปลาแซลมอนสุก 6 · ขนมปัง 4\nดาบยาวเล่มเดียว ถือไว้ในมือจะได้ผลของวิถีแห่งคมดาบ",
    "Stone tachi (Epic Fight) or katana (Simply Swords) · dark red leather outfit · 6 cooked salmon · 4 bread\nA single long blade; holding it activates Way of the Blade.")
add("kit.fallback", "ถ้าไม่ได้ติดตั้งม็อดต้นทาง จะได้ไอเทมเทียบเท่าจาก Minecraft ปกติแทน",
    "If a source mod is not installed, the vanilla equivalent is given instead.")
