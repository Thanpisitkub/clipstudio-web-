package com.fantasyclasses.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/** Server (gameplay) and client (HUD / language) configuration. */
public final class FcConfig {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final Server SERVER;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        Pair<Server, ForgeConfigSpec> s = new ForgeConfigSpec.Builder().configure(Server::new);
        SERVER = s.getLeft();
        SERVER_SPEC = s.getRight();
        Pair<Client, ForgeConfigSpec> c = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = c.getLeft();
        CLIENT_SPEC = c.getRight();
    }

    private FcConfig() {}

    public static final class Server {
        public final ForgeConfigSpec.DoubleValue classExpMultiplier;
        public final ForgeConfigSpec.DoubleValue skillDamageMultiplier;
        public final ForgeConfigSpec.BooleanValue unlockAllSkills;
        public final ForgeConfigSpec.BooleanValue giveStarterKit;
        public final ForgeConfigSpec.BooleanValue forceClassSelection;
        public final ForgeConfigSpec.BooleanValue applyClassHealth;
        public final ForgeConfigSpec.BooleanValue skillsHitPlayers;
        public final ForgeConfigSpec.BooleanValue skillsHitAllMobs;
        public final ForgeConfigSpec.IntValue partyExpSharePercent;
        public final ForgeConfigSpec.BooleanValue partyFriendlyFire;
        public final ForgeConfigSpec.IntValue partyMaxSize;
        public final ForgeConfigSpec.IntValue partyInviteSeconds;
        public final ForgeConfigSpec.IntValue leaderOfflineTransferSeconds;
        public final ForgeConfigSpec.IntValue memberOfflineExpireHours;
        public final ForgeConfigSpec.IntValue maxSkillPacketsPerSecond;

        Server(ForgeConfigSpec.Builder b) {
            b.comment("Class system").push("classes");
            classExpMultiplier = b.comment("Multiplier for all Class EXP gained (1.0 = default)")
                    .defineInRange("classExpMultiplier", 1.0, 0.1, 20.0);
            skillDamageMultiplier = b.comment("Multiplier for the damage of every active skill")
                    .defineInRange("skillDamageMultiplier", 1.0, 0.1, 10.0);
            unlockAllSkills = b.comment("Testing: unlock every skill of the class regardless of level")
                    .define("unlockAllSkills", false);
            giveStarterKit = b.comment("Give the class starter kit when a class is chosen")
                    .define("giveStarterKit", true);
            forceClassSelection = b.comment("Players without a class cannot close the class selection window")
                    .define("forceClassSelection", true);
            applyClassHealth = b.comment("Classes change max health (Mage lower, Warrior higher). Turn off to keep vanilla health")
                    .define("applyClassHealth", true);
            skillsHitPlayers = b.comment("Offensive skills may damage other players (also needs server PvP on). Party members are never hit when partyFriendlyFire is false")
                    .define("skillsHitPlayers", true);
            skillsHitAllMobs = b.comment("Offensive skills hit every mob (animals too). Turn off to hit only monsters and mobs that are attacking someone")
                    .define("skillsHitAllMobs", true);
            maxSkillPacketsPerSecond = b.comment("Anti-spam: skill packets per second accepted from one player")
                    .defineInRange("maxSkillPacketsPerSecond", 10, 2, 100);
            b.pop();

            b.comment("Party system").push("party");
            partyMaxSize = b.comment("Maximum members in a party")
                    .defineInRange("partyMaxSize", 5, 2, 8);
            partyInviteSeconds = b.comment("Seconds before a party invite expires")
                    .defineInRange("partyInviteSeconds", 60, 10, 600);
            leaderOfflineTransferSeconds = b.comment("Seconds a leader may stay offline before leadership moves to an online member")
                    .defineInRange("leaderOfflineTransferSeconds", 300, 0, 86400);
            memberOfflineExpireHours = b.comment("Hours a member may stay offline before being removed from the party (0 = never)")
                    .defineInRange("memberOfflineExpireHours", 72, 0, 8760);
            partyFriendlyFire = b.comment("Party members can damage each other with skills")
                    .define("partyFriendlyFire", false);
            partyExpSharePercent = b.comment("Percent of the Class EXP of a kill that nearby party members get as well (0 = no sharing)")
                    .defineInRange("partyExpSharePercent", 50, 0, 100);
            b.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.ConfigValue<String> language;
        public final ForgeConfigSpec.BooleanValue hudEnabled;
        public final ForgeConfigSpec.DoubleValue hudScale;
        public final ForgeConfigSpec.IntValue hudOffsetX;
        public final ForgeConfigSpec.IntValue hudOffsetY;
        public final ForgeConfigSpec.BooleanValue showKeyLabels;
        public final ForgeConfigSpec.BooleanValue hideEmptySlots;
        public final ForgeConfigSpec.BooleanValue partyHudEnabled;
        public final ForgeConfigSpec.IntValue partyHudX;
        public final ForgeConfigSpec.IntValue partyHudY;
        public final ForgeConfigSpec.BooleanValue showKitTooltip;

        Client(ForgeConfigSpec.Builder b) {
            b.comment("Interface").push("interface");
            language = b.comment("Language of the mod texts: th (Thai) or en (English)")
                    .define("language", "th");
            hudEnabled = b.comment("Show the 6-slot skill bar next to the hotbar").define("hudEnabled", true);
            hudScale = b.comment("Scale of the skill bar").defineInRange("hudScale", 1.0, 0.5, 2.0);
            hudOffsetX = b.comment("Move the skill bar horizontally (pixels)").defineInRange("hudOffsetX", 0, -600, 600);
            hudOffsetY = b.comment("Move the skill bar vertically (pixels, negative = up)").defineInRange("hudOffsetY", 0, -400, 400);
            showKeyLabels = b.comment("Show the key name above every slot").define("showKeyLabels", true);
            hideEmptySlots = b.comment("Hide slots that have no skill").define("hideEmptySlots", false);
            partyHudEnabled = b.comment("Show the party member list on the screen").define("partyHudEnabled", true);
            partyHudX = b.comment("Party list position X").defineInRange("partyHudX", 6, 0, 2000);
            partyHudY = b.comment("Party list position Y").defineInRange("partyHudY", 40, 0, 2000);
            showKitTooltip = b.comment("Show a tooltip line on starter kit items").define("showKitTooltip", true);
            b.pop();
        }
    }
}
