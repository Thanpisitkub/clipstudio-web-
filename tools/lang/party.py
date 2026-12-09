# -*- coding: utf-8 -*-
# Party system texts. key -> (thai, english)
T = {}

def add(k, th, en):
    assert k not in T, "duplicate key " + k
    T[k] = (th, en)

add("party.chat.prefix", "[ปาร์ตี้]", "[Party]")
add("party.role.leader", "หัวหน้า", "Leader")
add("party.role.member", "สมาชิก", "Member")
add("party.status.online", "ออนไลน์", "Online")
add("party.status.offline", "ออฟไลน์", "Offline")

# ---------------------------------------------------------------- notices
add("party.msg.created", "สร้างปาร์ตี้แล้ว — คุณเป็นหัวหน้า", "Party created — you are the leader.")
add("party.msg.invite_sent", "ส่งคำเชิญถึง {0} แล้ว", "Invitation sent to {0}.")
add("party.msg.invite_received", "{0} เชิญคุณเข้าปาร์ตี้ — ตอบรับในหน้าต่างคำเชิญ หรือพิมพ์ /party accept",
    "{0} invited you to a party — answer in the invitation window or type /party accept.")
add("party.msg.joined", "{0} เข้าร่วมปาร์ตี้", "{0} joined the party.")
add("party.msg.declined", "{0} ปฏิเสธคำเชิญของคุณ", "{0} declined your invitation.")
add("party.msg.you_declined", "คุณปฏิเสธคำเชิญแล้ว", "You declined the invitation.")
add("party.msg.you_kicked", "คุณถูกเตะออกจากปาร์ตี้", "You were removed from the party.")
add("party.msg.member_kicked", "{0} ถูกเตะออกจากปาร์ตี้", "{0} was removed from the party.")
add("party.msg.leader_changed", "{0} เป็นหัวหน้าปาร์ตี้คนใหม่", "{0} is the new party leader.")
add("party.msg.you_left", "คุณออกจากปาร์ตี้แล้ว", "You left the party.")
add("party.msg.member_left", "{0} ออกจากปาร์ตี้", "{0} left the party.")
add("party.msg.disbanded", "ปาร์ตี้ถูกยุบแล้ว", "The party was disbanded.")
add("party.msg.chat_on", "เปิดแชตปาร์ตี้ — ข้อความปกติจะส่งถึงปาร์ตี้เท่านั้น", "Party chat on — normal messages go to the party only.")
add("party.msg.chat_off", "ปิดแชตปาร์ตี้ — กลับสู่แชตปกติ", "Party chat off — back to normal chat.")
add("party.msg.invite_expired", "คำเชิญจาก {0} หมดอายุแล้ว", "The invitation from {0} has expired.")
add("party.msg.invite_expired_sent", "คำเชิญถึง {0} หมดอายุแล้ว", "Your invitation to {0} has expired.")
add("party.msg.member_online", "{0} ออนไลน์", "{0} is online.")
add("party.msg.member_offline", "{0} ออฟไลน์", "{0} went offline.")
add("party.msg.rejoined", "คุณกลับเข้าปาร์ตี้ของคุณแล้ว", "You are back in your party.")
add("party.msg.leader_auto", "หัวหน้า {0} ออฟไลน์นานเกินไป — โอนตำแหน่งให้ {1} อัตโนมัติ",
    "Leader {0} was offline for too long — leadership passed to {1}.")
add("party.msg.member_expired", "{0} ออฟไลน์นานเกินไปและถูกนำออกจากปาร์ตี้", "{0} was offline too long and was removed from the party.")

# ---------------------------------------------------------------- errors
add("party.err.already_in_party", "คุณอยู่ในปาร์ตี้อยู่แล้ว", "You are already in a party.")
add("party.err.not_in_party", "คุณไม่ได้อยู่ในปาร์ตี้", "You are not in a party.")
add("party.err.not_leader", "เฉพาะหัวหน้าปาร์ตี้เท่านั้นที่ทำได้", "Only the party leader can do that.")
add("party.err.full", "ปาร์ตี้เต็มแล้ว", "The party is full.")
add("party.err.self", "ทำกับตัวเองไม่ได้", "You cannot do that to yourself.")
add("party.err.target_in_party", "ผู้เล่นคนนั้นอยู่ในปาร์ตี้แล้ว", "That player is already in a party.")
add("party.err.already_invited", "เชิญผู้เล่นคนนี้ไปแล้ว — รอให้คำเชิญหมดอายุก่อน", "That player was already invited — wait until the invitation expires.")
add("party.err.no_invite", "ไม่มีคำเชิญที่รออยู่", "There is no pending invitation.")
add("party.err.which_invite", "มีคำเชิญหลายรายการ — ระบุชื่อผู้เชิญ เช่น /party accept ชื่อ", "You have several invitations — name the inviter, e.g. /party accept name.")
add("party.err.invite_expired", "คำเชิญหมดอายุแล้ว", "The invitation has expired.")
add("party.err.not_member", "ไม่พบสมาชิกคนนั้นในปาร์ตี้ของคุณ", "That player is not a member of your party.")
add("party.err.target_offline", "ผู้เล่นคนนั้นไม่ได้ออนไลน์", "That player is not online.")
add("party.err.party_gone", "ปาร์ตี้นั้นไม่มีอยู่แล้ว", "That party no longer exists.")
add("party.err.generic", "ทำรายการไม่สำเร็จ", "That did not work.")

# ---------------------------------------------------------------- /party list
add("party.cmd.list_header", "สมาชิกปาร์ตี้ ({0}/{1}):", "Party members ({0}/{1}):")
add("party.cmd.list_line", "• {0} — {1} · {2} · {3} Lv.{4}", "• {0} — {1} · {2} · {3} Lv.{4}")
