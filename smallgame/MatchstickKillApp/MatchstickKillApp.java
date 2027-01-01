package com.matchstickkill;

import javafx.animation.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;

public class MatchstickKillApp extends Application {

    // ==================== 关于信息 ====================
    public static final String APP_VERSION   = "27.1";
    public static final String COPYRIGHT_A   = "© 946073 2026-2027";
    public static final String COPYRIGHT_B   = "© HighspeedUnion 2022-2027";
    public static final String GITHUB_PYTHON = "https://github.com/946073/Card";
    public static final String GITHUB_JAVA   = "https://github.com/HighspeedUnion/luck-money-help";

    // ==================== 数据模型 ====================
    public static class Card {
        public enum Type {
            ATTACK, PHYSICAL, MAGIC, HEAL, DODGE, OMNISHIELD,
            RAGE, ANESTHETIC, MEDITATE, DISMANTLE, STEAL, DUEL, EQUIP,
            HEAVY_ATTACK, POISON, BURN, FREEZE, TRAP, BIG_HEAL,
            DRAW_TWO, LIFESTEAL, CLEANSE, DOUBLE_ATTACK, RANDOM_FATE,
            POWER_UP, SILENCE, WAR_DRUM
        }
        public final String name;
        public final Type type;
        public final int value;
        public final String desc;
        public Card(String n, Type t, int v, String d) { name = n; type = t; value = v; desc = d; }
        @Override public String toString() { return name; }
    }

    public static class Equipment {
        public enum Type { WEAPON("武器"), ARMOR("防具"), ACCESSORY("辅助");
            public final String label; Type(String l) { label = l; } }
        public final String name;
        public final Type type;
        public final String owner;
        public final String desc;
        public Equipment(String n, Type t, String o, String d) { name = n; type = t; owner = o; desc = d; }
    }

    public record CharacterData(String key, String name, int hp, int atk, int matk,
                                 String desc, String passive, Map<String, Skill> skills) {
        public record Skill(String name, int cd) {}
        public static CharacterData of(String k, String n, int h, int a, int m, String d, String p, Skill... s) {
            Map<String, Skill> m2 = new LinkedHashMap<>();
            for (int i = 0; i < s.length; i++) m2.put(String.valueOf(i + 1), s[i]);
            return new CharacterData(k, n, h, a, m, d, p, Map.copyOf(m2));
        }
        public static Skill skill(String n, int c) { return new Skill(n, c); }
    }

    public static class EquipmentRegistry {
        public record Tmpl(String name, Equipment.Type type, String owner, String desc) {}
        public static final Map<String, Tmpl> TEMPLATES = new LinkedHashMap<>();
        static {
            reg("加特林", Equipment.Type.WEAPON, null, "解除每回合攻击上限");
            reg("防弹背心", Equipment.Type.ARMOR, null, "首次物理伤害-1");
            reg("能量护盾", Equipment.Type.ARMOR, null, "抵挡1点伤害");
            reg("机械猎犬", Equipment.Type.ACCESSORY, null, "攻击时1/3概率+1伤害");
            reg("飞行滑板", Equipment.Type.ACCESSORY, null, "受伤时1/3概率闪避");
            reg("重甲犀牛", Equipment.Type.ACCESSORY, null, "HP上限+1");
            reg("幽灵马车", Equipment.Type.ACCESSORY, null, "下回合首次技能伤害-1");
            reg("脉冲炮", Equipment.Type.WEAPON, "冷锋", "法攻+1");
            reg("雷羽弓", Equipment.Type.WEAPON, "吕山", "物攻+1（专属：法攻+1）");
            reg("火焰之刃", Equipment.Type.WEAPON, "钟离", "物攻+1（专属：HP上限+1）");
            reg("熔岩动力戟", Equipment.Type.WEAPON, "帝郡", "非专属时法攻+1");
            reg("空间之刃", Equipment.Type.WEAPON, "玖恒", "非专属时物攻+1");
            reg("寒冰之刃", Equipment.Type.WEAPON, "利刃", "法攻+1（专属：HP上限+1）");
            reg("剑匣", Equipment.Type.WEAPON, "秦默", "普攻+1");
            reg("剧毒之镰", Equipment.Type.WEAPON, "毒猎", "非专属时物攻+1");
            reg("双枪", Equipment.Type.WEAPON, "枪手", "普攻+1，攻击上限+1");
            reg("创造之墙", Equipment.Type.ARMOR, "罗伊", "HP上限+2（非专属+1）");
            reg("烟雾掩护", Equipment.Type.ARMOR, "拾荒者", "非专属时HP上限+1");
            reg("医疗包", Equipment.Type.ACCESSORY, "多斯", "一技能CD-2");
            reg("灵魂护符", Equipment.Type.ACCESSORY, null, "HP上限+2");
            reg("剧毒戒指", Equipment.Type.ACCESSORY, null, "攻击附带1回合中毒");
            reg("风行者披风", Equipment.Type.ARMOR, null, "受伤时1/4概率闪避");
        }
        static void reg(String n, Equipment.Type t, String o, String d) { TEMPLATES.put(n, new Tmpl(n, t, o, d)); }
    }

    public static class CharacterRegistry {
        public static final Map<String, CharacterData> CHARS = new LinkedHashMap<>();
        static {
            CHARS.put("1", CharacterData.of("1", "拾荒者", 6, 1, 1, "高坦度装备拉扯坦克", "装备上限3件",
                    CharacterData.skill("劫掠", 0), CharacterData.skill("废土壁垒", 5)));
            CHARS.put("2", CharacterData.of("2", "毒猎", 5, 2, 1, "持续磨血+资源压制", "无",
                    CharacterData.skill("噬血", 3), CharacterData.skill("猎击", 3), CharacterData.skill("腐毒侵蚀", 5)));
            CHARS.put("3", CharacterData.of("3", "罗伊", 5, 1, 2, "法伤抗压坦克", "无",
                    CharacterData.skill("速击", 3), CharacterData.skill("坚防", 3), CharacterData.skill("坚韧蜕变", 5)));
            CHARS.put("4", CharacterData.of("4", "吕山", 3, 2, 1, "手牌爆发+单控收割", "无",
                    CharacterData.skill("瞬身闪避", 3), CharacterData.skill("电击眩晕", 3), CharacterData.skill("狂击增幅", 5)));
            CHARS.put("5", CharacterData.of("5", "钟离", 2, 2, 2, "高频小技能输出", "无",
                    CharacterData.skill("固本", 2), CharacterData.skill("剑击", 2), CharacterData.skill("火焰灼烧", 5)));
            CHARS.put("6", CharacterData.of("6", "利刃", 3, 2, 1, "纯粹后期成长输出", "无",
                    CharacterData.skill("冰墙", 3), CharacterData.skill("突刺", 3), CharacterData.skill("寒冰增幅", 5)));
            CHARS.put("7", CharacterData.of("7", "枪手", 4, 2, 1, "冷却压制+强控", "无",
                    CharacterData.skill("迟滞弹", 3), CharacterData.skill("禁锢射击", 3), CharacterData.skill("时空回溯", 5)));
            CHARS.put("8", CharacterData.of("8", "帝郡", 4, 1, 2, "持续减益+伤害转移", "无",
                    CharacterData.skill("瞬闪", 3), CharacterData.skill("焚身灼烧", 3), CharacterData.skill("罪罚锁狱", 5)));
            CHARS.put("9", CharacterData.of("9", "冷锋", 3, 1, 2, "防御兜底+高额法伤", "无",
                    CharacterData.skill("壁垒守护", 3), CharacterData.skill("激光", 3), CharacterData.skill("浮游炮", 5)));
            CHARS.put("10", CharacterData.of("10", "秦默", 2, 2, 2, "手牌博弈+有限复活", "无",
                    CharacterData.skill("傀儡术", 3), CharacterData.skill("锐击", 3), CharacterData.skill("复生献祭", 5)));
            CHARS.put("11", CharacterData.of("11", "玖恒", 4, 1, 1, "装备拓展+强控", "无",
                    CharacterData.skill("拓械", 3), CharacterData.skill("锁滞", 3), CharacterData.skill("战威增幅", 5)));
            CHARS.put("12", CharacterData.of("12", "多斯", 3, 1, 1, "全队持续续航核心", "每回合回血",
                    CharacterData.skill("愈护", 3), CharacterData.skill("速愈调度", 3), CharacterData.skill("复生仪式", 8)));
        }
    }

    public static class Player {
        public static final Set<String> DEFENSE_SKILLS = Set.of("瞬身闪避","瞬闪","冰墙","壁垒守护","坚防");
        public String name;
        public int baseAtk, baseMatk, baseMaxHp, atk, matk, maxHp, hp;
        public CharacterData charData; public String charName;
        public List<Card> hand = new ArrayList<>();
        public Map<String, Integer> cooldowns = new LinkedHashMap<>();
        public List<Equipment> equipment = new ArrayList<>();
        public int extraSlots = 0;
        public boolean skipNextTurn, skipFullTurn, damageDoubleTurn, meditateUsedThisTurn;
        public int poisonTurns, burnTurns, doubleAttackLeft, dodgeTokens, extraAttackTokens, reviveCount;
        public boolean vestUsedThisTurn; public int energyShieldHp;
        public boolean transferActive; public Player transferTarget; public int silenceTurns;
        public Integer lastTurnHp;
        public Player(String n, int hp, int a, int m, CharacterData cd) {
            name = n; baseMaxHp = hp; baseAtk = a; baseMatk = m; maxHp = hp; this.hp = hp;
            atk = a; matk = m; charData = cd; charName = cd.name();
            for (String sid : cd.skills().keySet()) cooldowns.put(sid, 0);
        }
        public int getHandLimit() { return 20; }
        public boolean drawCard(Card c) { if (hand.size() >= getHandLimit()) return false; hand.add(c); return true; }
        public void recalcStats() {
            int ab = 0, mb = 0, hb = 0;
            for (Equipment eq : equipment) {
                boolean own = charName.equals(eq.owner);
                switch (eq.name) {
                    case "重甲犀牛" -> hb += 1;
                    case "脉冲炮" -> mb += 1;
                    case "雷羽弓" -> { ab += 1; if (own) mb += 1; }
                    case "火焰之刃" -> { ab += 1; if (own) hb += 1; }
                    case "熔岩动力戟" -> { if (!own) mb += 1; }
                    case "空间之刃" -> { if (!own) ab += 1; }
                    case "寒冰之刃" -> { mb += 1; if (own) hb += 1; }
                    case "剧毒之镰" -> { if (!own) ab += 1; }
                    case "创造之墙" -> hb += own ? 2 : 1;
                    case "烟雾掩护" -> { if (!own) hb += 1; }
                    case "灵魂护符" -> hb += 2;
                }
            }
            atk = baseAtk + ab; matk = baseMatk + mb; maxHp = baseMaxHp + hb;
            if (hp > maxHp) hp = maxHp;
        }
        public int equipmentLimit() { return "拾荒者".equals(charName) ? 3 : 1; }
        public boolean canEquip(Equipment eq) {
            long cnt = equipment.stream().filter(e -> e.type == eq.type).count();
            int lim = equipmentLimit() + ("玖恒".equals(charName) ? extraSlots : 0);
            return cnt < lim;
        }
        public boolean hasEquip(String n) { return equipment.stream().anyMatch(e -> e.name.equals(n)); }
        public void reduceCooldowns() { cooldowns.replaceAll((k, v) -> Math.max(0, v - 1)); }
        public boolean skillReady(String sid) { return cooldowns.getOrDefault(sid, 0) == 0; }
    }

    // ==================== 游戏引擎 ====================
    public static class GameEngine {
        private final Consumer<String> logger;
        private final Consumer<Player> onGameOver;
        private final Random random = new Random();
        public List<Card> deck;
        public Player[] players;
        public int currentIdx = 0;
        public int turn = 1, attackCardsUsed = 0;
        public boolean gameOver = false;

        public GameEngine(Consumer<String> logger, Consumer<Player> onGameOver) {
            this.logger = logger; this.onGameOver = onGameOver;
        }
        void log(String s) { logger.accept(s); }
        public Player current() { return players[currentIdx]; }
        public Player opponent() { return players[1 - currentIdx]; }

        public void init(String k1, String k2) {
            initDeck();
            var c1 = CharacterRegistry.CHARS.get(k1);
            var c2 = CharacterRegistry.CHARS.get(k2);
            players = new Player[]{
                    new Player("玩家1", c1.hp(), c1.atk(), c1.matk(), c1),
                    new Player("玩家2", c2.hp(), c2.atk(), c2.matk(), c2)
            };
            for (int i = 0; i < 3; i++) {
                if (!deck.isEmpty()) players[0].drawCard(deck.remove(deck.size() - 1));
                if (!deck.isEmpty()) players[1].drawCard(deck.remove(deck.size() - 1));
            }
            currentIdx = 0;
        }

        private void initDeck() {
            deck = new ArrayList<>();
            for (int i = 0; i < 8; i++) deck.add(new Card("普攻·直击", Card.Type.ATTACK, 1, "造成1点伤害"));
            for (int i = 0; i < 4; i++) deck.add(new Card("普攻·重击", Card.Type.ATTACK, 2, "造成2点伤害"));
            for (int i = 0; i < 5; i++) deck.add(new Card("物理攻击", Card.Type.PHYSICAL, 0, "造成当前物攻"));
            for (int i = 0; i < 5; i++) deck.add(new Card("法术攻击", Card.Type.MAGIC, 0, "造成当前法攻"));
            for (int i = 0; i < 10; i++) deck.add(new Card("疗伤", Card.Type.HEAL, 1, "回复1点生命"));
            for (int i = 0; i < 10; i++) deck.add(new Card("躲闪", Card.Type.DODGE, 1, "获得1层护盾"));
            for (int i = 0; i < 2; i++) deck.add(new Card("全能盾牌", Card.Type.OMNISHIELD, 2, "获得2层护盾"));
            for (int i = 0; i < 3; i++) deck.add(new Card("狂暴剂", Card.Type.RAGE, 0, "本回合伤害翻倍"));
            for (int i = 0; i < 3; i++) deck.add(new Card("麻醉剂", Card.Type.ANESTHETIC, 0, "跳过对手整个回合"));
            for (int i = 0; i < 3; i++) deck.add(new Card("沉思", Card.Type.MEDITATE, 0, "抽5张牌"));
            for (int i = 0; i < 7; i++) deck.add(new Card("拆除", Card.Type.DISMANTLE, 0, "随机拆除对手装备"));
            for (int i = 0; i < 5; i++) deck.add(new Card("抢夺", Card.Type.STEAL, 0, "抢走对手一件装备"));
            deck.add(new Card("决斗", Card.Type.DUEL, 0, "造成2点伤害并弃对手一张牌"));
            for (String n : EquipmentRegistry.TEMPLATES.keySet()) deck.add(new Card(n, Card.Type.EQUIP, 0, "装备"));
            for (int i = 0; i < 4; i++) deck.add(new Card("重击", Card.Type.HEAVY_ATTACK, 3, "造成3点伤害"));
            for (int i = 0; i < 4; i++) deck.add(new Card("毒瓶", Card.Type.POISON, 0, "中毒3回合"));
            for (int i = 0; i < 4; i++) deck.add(new Card("火把", Card.Type.BURN, 0, "灼烧3回合"));
            for (int i = 0; i < 3; i++) deck.add(new Card("冰封", Card.Type.FREEZE, 0, "跳过对手下回合出牌"));
            for (int i = 0; i < 4; i++) deck.add(new Card("陷阱", Card.Type.TRAP, 2, "获得2层护盾"));
            for (int i = 0; i < 5; i++) deck.add(new Card("大治疗", Card.Type.BIG_HEAL, 2, "回复2点生命"));
            for (int i = 0; i < 4; i++) deck.add(new Card("侦察", Card.Type.DRAW_TWO, 0, "抽2张牌"));
            for (int i = 0; i < 4; i++) deck.add(new Card("吸血", Card.Type.LIFESTEAL, 0, "造成1点并回复1点"));
            for (int i = 0; i < 3; i++) deck.add(new Card("净化", Card.Type.CLEANSE, 0, "移除中毒和灼烧"));
            for (int i = 0; i < 4; i++) deck.add(new Card("猛攻", Card.Type.DOUBLE_ATTACK, 0, "下一张攻击翻倍"));
            for (int i = 0; i < 2; i++) deck.add(new Card("命运骰子", Card.Type.RANDOM_FATE, 0, "随机效果"));
            for (int i = 0; i < 4; i++) deck.add(new Card("强化", Card.Type.POWER_UP, 0, "本回合+1伤害"));
            for (int i = 0; i < 3; i++) deck.add(new Card("沉默", Card.Type.SILENCE, 0, "下回合无法技能"));
            for (int i = 0; i < 4; i++) deck.add(new Card("战鼓", Card.Type.WAR_DRUM, 0, "抽1张并获得1层护盾"));
            Collections.shuffle(deck, random);
        }

        public void startTurn() {
            if (gameOver) return;
            Player p = current();
            attackCardsUsed = 0;
            log("═══ 回合 " + turn + " · " + p.name + " ═══");
            if (p.skipFullTurn) {
                log("💉 " + p.name + " 被跳过整个回合！");
                p.skipFullTurn = false;
                drawPhase(true);
                endTurnLogic();
                return;
            }
            p.damageDoubleTurn = false; p.meditateUsedThisTurn = false;
            p.vestUsedThisTurn = false;
            if ("多斯".equals(p.charName)) { p.hp = Math.min(p.maxHp, p.hp + 1); log("✨ 多斯被动回血"); }
            if (p.poisonTurns > 0) { p.hp -= 1; p.poisonTurns--; log("☠ " + p.name + " 中毒 -1"); }
            if (p.burnTurns > 0) { p.hp -= 1; p.burnTurns--; log("🔥 " + p.name + " 灼烧 -1"); }
            if (p.hasEquip("能量护盾") && p.energyShieldHp == 0) p.energyShieldHp = 1;
            if (p.hp <= 0 && checkDeath(p)) return;
            drawPhase(p.skipNextTurn);
            if (p.skipNextTurn) {
                log("⛔ 跳过出牌阶段");
                p.skipNextTurn = false;
                endTurnLogic();
            }
        }

        private void drawPhase(boolean skipped) {
            Player p = current();
            int c = p.hand.isEmpty() ? 3 : (skipped ? 1 : 2);
            int d = 0;
            for (int i = 0; i < c; i++) if (!deck.isEmpty() && p.drawCard(deck.remove(deck.size() - 1))) d++;
            log("💫 " + p.name + " 摸了 " + d + " 张牌");
        }

        public void endTurn() {
            if (gameOver) return;
            Player p = current();
            p.reduceCooldowns();
            if ("枪手".equals(p.charName)) p.lastTurnHp = p.hp;
            p.transferActive = false; p.transferTarget = null; p.extraAttackTokens = 0;
            if (p.silenceTurns > 0) p.silenceTurns--;
            endTurnLogic();
        }

        private void endTurnLogic() {
            currentIdx = 1 - currentIdx; turn++;
            startTurn();
        }

        public boolean playCard(int idx) {
            if (gameOver) return false;
            Player p = current(); Player o = opponent();
            if (idx < 0 || idx >= p.hand.size()) return false;
            Card card = p.hand.get(idx);
            log("🎴 " + p.name + " 打出【" + card.name + "】");
            switch (card.type) {
                case ATTACK, PHYSICAL, MAGIC, HEAVY_ATTACK -> {
                    int lim = p.hasEquip("加特林") ? 999 : ("枪手".equals(p.charName) && p.hasEquip("双枪") ? 3 : 2);
                    if (attackCardsUsed >= lim && p.extraAttackTokens == 0) { log("⚠ 攻击次数已满"); return false; }
                    if (p.extraAttackTokens > 0) p.extraAttackTokens--;
                    attackCardsUsed++;
                    int dmg = card.type == Card.Type.ATTACK || card.type == Card.Type.HEAVY_ATTACK ? card.value
                            : (card.type == Card.Type.PHYSICAL ? p.atk : p.matk);
                    if (card.type == Card.Type.ATTACK && (p.hasEquip("剑匣") || ("枪手".equals(p.charName) && p.hasEquip("双枪")))) dmg++;
                    if (p.doubleAttackLeft > 0) { dmg *= 2; p.doubleAttackLeft--; log("🔥 狂击翻倍"); }
                    if (p.damageDoubleTurn) { dmg *= 2; log("⚡ 狂暴翻倍"); }
                    if (p.hasEquip("机械猎犬") && random.nextDouble() < 1.0 / 3) { dmg++; log("🐕 猎犬追伤"); }
                    p.hand.remove(idx);
                    log("⚔ 造成 " + dmg + " 点伤害");
                    applyDamage(o, dmg);
                }
                case HEAL, BIG_HEAL -> { int a = card.value; p.hp = Math.min(p.maxHp, p.hp + a); log("💚 +" + a); p.hand.remove(idx); }
                case DODGE -> { p.dodgeTokens++; log("💨 +1护盾"); p.hand.remove(idx); }
                case OMNISHIELD, TRAP -> { p.dodgeTokens += card.value; log("🛡 +" + card.value + "护盾"); p.hand.remove(idx); }
                case RAGE -> { p.damageDoubleTurn = true; log("🔥 本回合翻倍"); p.hand.remove(idx); }
                case ANESTHETIC -> {
                    if (o.skipFullTurn) return false;
                    o.skipFullTurn = true; log("💉 麻醉 " + o.name); p.hand.remove(idx);
                }
                case MEDITATE -> {
                    if (p.meditateUsedThisTurn) return false;
                    p.meditateUsedThisTurn = true; p.hand.remove(idx);
                    int d = 0;
                    for (int i = 0; i < 5; i++) if (!deck.isEmpty() && p.drawCard(deck.remove(deck.size() - 1))) d++;
                    log("📖 沉思抽 " + d);
                }
                case DISMANTLE -> {
                    if (o.equipment.isEmpty()) return false;
                    var rm = o.equipment.remove(random.nextInt(o.equipment.size()));
                    o.recalcStats(); log("🔨 拆 " + rm.name); p.hand.remove(idx);
                }
                case STEAL -> {
                    for (var eq : new ArrayList<>(o.equipment)) if (p.canEquip(eq)) {
                        o.equipment.remove(eq); o.recalcStats(); p.equipment.add(eq); p.recalcStats();
                        log("🎯 抢 " + eq.name); p.hand.remove(idx); return true;
                    }
                    log("⚠ 装备栏满"); return false;
                }
                case EQUIP -> {
                    var t = EquipmentRegistry.TEMPLATES.get(card.name);
                    if (t == null) return false;
                    Equipment eq = new Equipment(t.name(), t.type(), t.owner(), t.desc());
                    if (!p.canEquip(eq)) { log("⚠ 装备栏满"); return false; }
                    p.hand.remove(idx); p.equipment.add(eq); p.recalcStats(); log("⚙ 装备 " + eq.name);
                }
                case POISON -> { o.poisonTurns = 3; log("☠ 中毒3回合"); p.hand.remove(idx); }
                case BURN -> { o.burnTurns = 3; log("🔥 灼烧3回合"); p.hand.remove(idx); }
                case FREEZE -> { o.skipNextTurn = true; log("❄ 冰封"); p.hand.remove(idx); }
                case DRAW_TWO -> {
                    p.hand.remove(idx);
                    int d = 0; for (int i = 0; i < 2; i++) if (!deck.isEmpty() && p.drawCard(deck.remove(deck.size() - 1))) d++;
                    log("🔍 抽 " + d);
                }
                case LIFESTEAL -> { p.hand.remove(idx); log("🩸 吸血"); applyDamage(o, 1); p.hp = Math.min(p.maxHp, p.hp + 1); }
                case CLEANSE -> { boolean r = false; if (p.poisonTurns > 0) { p.poisonTurns = 0; r = true; } if (p.burnTurns > 0) { p.burnTurns = 0; r = true; } log(r ? "✨ 净化" : "⚠ 无状态"); p.hand.remove(idx); }
                case DOUBLE_ATTACK -> { p.doubleAttackLeft = 1; log("💪 下张攻击翻倍"); p.hand.remove(idx); }
                case RANDOM_FATE -> {
                    p.hand.remove(idx);
                    int roll = random.nextInt(6) + 1;
                    log("🎲 掷出 " + roll);
                    switch (roll) {
                        case 1 -> applyDamage(o, 1);
                        case 2 -> p.hp = Math.min(p.maxHp, p.hp + 1);
                        case 3 -> { if (!deck.isEmpty() && p.drawCard(deck.remove(deck.size() - 1))) log("🎴 抽1"); }
                        case 4 -> p.dodgeTokens += 1;
                        case 5 -> { if (!o.hand.isEmpty()) o.hand.remove(random.nextInt(o.hand.size())); }
                        case 6 -> applyDamage(o, 2);
                    }
                }
                case POWER_UP -> { p.atk++; p.matk++; log("⚡ 攻击+1"); p.hand.remove(idx); }
                case SILENCE -> { o.silenceTurns = 1; log("🤐 沉默 " + o.name); p.hand.remove(idx); }
                case WAR_DRUM -> {
                    p.hand.remove(idx);
                    if (!deck.isEmpty() && p.drawCard(deck.remove(deck.size() - 1))) log("🥁 抽1");
                    p.dodgeTokens += 1; log("🥁 +1护盾");
                }
                case DUEL -> {
                    p.hand.remove(idx);
                    applyDamage(o, 2);
                    if (!o.hand.isEmpty()) o.hand.remove(random.nextInt(o.hand.size()));
                    log("⚔ 决斗");
                }
            }
            return true;
        }

        public boolean useSkill(String sid) {
            if (gameOver) return false;
            Player p = current(); Player o = opponent();
            var sk = p.charData.skills().get(sid);
            if (sk == null || !p.skillReady(sid)) return false;
            if (Player.DEFENSE_SKILLS.contains(sk.name())) { log("⚠ 防御技能需受伤时使用"); return false; }
            if (p.silenceTurns > 0) { log("🤐 被沉默"); return false; }
            log("✨ " + p.name + " 使用【" + sk.name() + "】");
            switch (sk.name()) {
                case "噬血" -> { applyDamage(o, 1); p.hp = Math.min(p.maxHp, p.hp + 1); }
                case "猎击", "剑击", "火焰灼烧", "浮游炮", "锐击" -> applyDamage(o, 2);
                case "腐毒侵蚀" -> o.poisonTurns = 3;
                case "速击", "激光", "突刺" -> applyDamage(o, 1);
                case "坚韧蜕变" -> { p.baseMaxHp++; p.baseAtk++; p.recalcStats(); }
                case "寒冰增幅" -> { p.baseAtk++; p.baseMatk++; p.recalcStats(); }
                case "电击眩晕", "禁锢射击", "锁滞" -> o.skipNextTurn = true;
                case "狂击增幅" -> p.doubleAttackLeft = 2;
                case "固本", "愈护" -> p.hp = Math.min(p.maxHp, p.hp + 1);
                case "迟滞弹" -> { for (var e : o.cooldowns.entrySet()) if (e.getValue() > 0) e.setValue(e.getValue() + 2); }
                case "时空回溯" -> { if (p.lastTurnHp != null) p.hp = p.lastTurnHp; }
                case "瞬闪", "壁垒守护", "瞬身闪避" -> p.dodgeTokens += 1;
                case "冰墙", "坚防", "废土壁垒" -> p.dodgeTokens += 2;
                case "焚身灼烧" -> o.burnTurns = 3;
                case "罪罚锁狱" -> { p.transferActive = true; p.transferTarget = o; }
                case "战威增幅" -> p.damageDoubleTurn = true;
                case "速愈调度" -> p.cooldowns.put("1", Math.max(0, p.cooldowns.getOrDefault("1", 0) - 2));
                case "拓械" -> p.extraSlots++;
                case "劫掠" -> { if (!o.hand.isEmpty()) { var c = o.hand.remove(random.nextInt(o.hand.size())); if (!p.drawCard(c)) o.hand.add(c); } }
                case "傀儡术" -> { if (!o.hand.isEmpty()) o.hand.remove(random.nextInt(o.hand.size())); }
                case "复生献祭", "复生仪式" -> { log("⚠ 濒死时自动触发"); return false; }
            }
            p.cooldowns.put(sid, sk.cd());
            return true;
        }

        private void applyDamage(Player t, int dmg) {
            if (t.hasEquip("飞行滑板") && random.nextDouble() < 1.0 / 3) { log("🛹 " + t.name + " 闪避"); return; }
            if (t.hasEquip("风行者披风") && random.nextDouble() < 1.0 / 4) { log("🌪 " + t.name + " 闪避"); return; }
            if (t.dodgeTokens > 0) {
                int a = Math.min(t.dodgeTokens, dmg);
                t.dodgeTokens -= a; dmg -= a;
                if (a > 0) log("🛡 护盾抵挡 " + a);
            }
            if (t.hasEquip("防弹背心") && !t.vestUsedThisTurn) { t.vestUsedThisTurn = true; dmg = Math.max(0, dmg - 1); }
            if (t.energyShieldHp > 0) { t.energyShieldHp--; dmg = Math.max(0, dmg - 1); }
            t.hp -= dmg;
            log("   → " + t.name + " HP=" + t.hp + "/" + t.maxHp);
            if (t.transferActive && t.transferTarget != null && dmg > 0) {
                t.transferTarget.hp -= dmg; t.hp += dmg;
                if (t.transferTarget.hp <= 0) checkDeath(t.transferTarget);
            }
            if (t.hp <= 0) checkDeath(t);
        }

        private boolean checkDeath(Player p) {
            if (p.hp > 0) return false;
            if ("多斯".equals(p.charName) && p.reviveCount < 1) {
                p.hp = p.maxHp; p.reviveCount++; log("✨ 多斯复生"); return false;
            }
            if ("秦默".equals(p.charName) && p.reviveCount < 2) {
                int cost = p.reviveCount == 0 ? 5 : 10;
                if (p.hand.size() >= cost) {
                    for (int i = 0; i < cost; i++) p.hand.remove(p.hand.size() - 1);
                    p.hp = p.maxHp; p.reviveCount++; log("✨ 秦默复活"); return false;
                }
            }
            log("💀 " + p.name + " 阵亡！");
            gameOver = true;
            onGameOver.accept(p);
            return true;
        }

        public void unequip(int idx) {
            Player p = current();
            if (idx < 0 || idx >= p.equipment.size()) return;
            var eq = p.equipment.remove(idx);
            p.recalcStats();
            log("🔓 卸下 " + eq.name);
        }
    }

    // ==================== 卡牌纹理 ====================
    static String iconFor(Card.Type t) {
        return switch (t) {
            case ATTACK -> "⚔"; case PHYSICAL -> "🗡"; case MAGIC -> "✦"; case HEAL -> "✚";
            case DODGE -> "◈"; case OMNISHIELD -> "❖"; case RAGE -> "♨"; case ANESTHETIC -> "💉";
            case MEDITATE -> "☯"; case DISMANTLE -> "🔨"; case STEAL -> "✦"; case DUEL -> "⚔";
            case EQUIP -> "⚙"; case HEAVY_ATTACK -> "⚔"; case POISON -> "☠"; case BURN -> "🔥";
            case FREEZE -> "❄"; case TRAP -> "⬢"; case BIG_HEAL -> "✚"; case DRAW_TWO -> "🔍";
            case LIFESTEAL -> "🩸"; case CLEANSE -> "✨"; case DOUBLE_ATTACK -> "⚡"; case RANDOM_FATE -> "🎲";
            case POWER_UP -> "⚡"; case SILENCE -> "🤐"; case WAR_DRUM -> "🥁";
        };
    }

    static String[] colorsFor(Card.Type t) {
        return switch (t) {
            case ATTACK, HEAVY_ATTACK -> new String[]{"#e74c3c", "#c0392b"};
            case PHYSICAL -> new String[]{"#d35400", "#a04000"};
            case MAGIC -> new String[]{"#8e44ad", "#5b2c6f"};
            case HEAL, BIG_HEAL -> new String[]{"#27ae60", "#1e8449"};
            case DODGE -> new String[]{"#3498db", "#21618c"};
            case OMNISHIELD, TRAP -> new String[]{"#1abc9c", "#0e6655"};
            case RAGE, POWER_UP -> new String[]{"#f39c12", "#b9770e"};
            case ANESTHETIC -> new String[]{"#6c3483", "#4a235a"};
            case MEDITATE -> new String[]{"#5d6d7e", "#2c3e50"};
            case DISMANTLE -> new String[]{"#7e5109", "#4d3505"};
            case STEAL -> new String[]{"#f4d03f", "#b7950b"};
            case DUEL -> new String[]{"#922b21", "#641e16"};
            case EQUIP -> new String[]{"#95a5a6", "#5d6d7e"};
            case POISON -> new String[]{"#1e8449", "#0b5345"};
            case BURN -> new String[]{"#e67e22", "#a04000"};
            case FREEZE -> new String[]{"#5dade2", "#2874a6"};
            case DRAW_TWO -> new String[]{"#85c1e9", "#2874a6"};
            case LIFESTEAL -> new String[]{"#a93226", "#7b241c"};
            case CLEANSE -> new String[]{"#ecf0f1", "#bdc3c7"};
            case DOUBLE_ATTACK -> new String[]{"#e74c3c", "#922b21"};
            case RANDOM_FATE -> new String[]{"#9b59b6", "#e67e22", "#3498db"};
            case SILENCE -> new String[]{"#566573", "#2c3e50"};
            case WAR_DRUM -> new String[]{"#c0392b", "#7b241c"};
        };
    }

    static Background cardBackground(Card.Type t) {
        String[] cs = colorsFor(t);
        List<Stop> stops = new ArrayList<>();
        for (int i = 0; i < cs.length; i++) stops.add(new Stop((double) i / (cs.length - 1), Color.web(cs[i])));
        LinearGradient g = new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, stops);
        return new Background(new BackgroundFill(g, new CornerRadii(10), Insets.EMPTY));
    }

    static Border cardBorder(Card.Type t, boolean hover) {
        String[] cs = colorsFor(t);
        Color c = Color.web(cs[0]).brighter();
        return new Border(new BorderStroke(
                hover ? c : Color.web("#00000055"),
                BorderStrokeStyle.SOLID,
                new CornerRadii(10),
                new BorderWidths(hover ? 3 : 1.5)));
    }

    // ==================== 模式枚举 ====================
    public enum GameMode { PVE_AI, PVP_LOCAL, HOST_NET, CLIENT_NET }

    // ==================== 网络通信 ====================
    static final int DEFAULT_PORT = 52330;

    public static class NetworkPeer {
        public interface Listener {
            void onMessage(String line);
            void onDisconnect(String reason);
        }
        private Socket socket;
        private BufferedReader in;
        private BufferedWriter out;
        private Listener listener;
        private volatile boolean closed = false;

        public void setListener(Listener l) { listener = l; }
        public void attach(Socket s) throws IOException {
            socket = s;
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"));
            Thread t = new Thread(this::readLoop, "net-read");
            t.setDaemon(true);
            t.start();
        }
        private void readLoop() {
            try {
                String line;
                while (!closed && (line = in.readLine()) != null) {
                    String l = line;
                    Platform.runLater(() -> { if (listener != null) listener.onMessage(l); });
                }
                if (!closed) Platform.runLater(() -> { if (listener != null) listener.onDisconnect("连接关闭"); });
            } catch (IOException e) {
                if (!closed) Platform.runLater(() -> { if (listener != null) listener.onDisconnect(e.getMessage()); });
            }
        }
        public synchronized void send(String line) {
            if (out == null) return;
            try { out.write(line); out.write('\n'); out.flush(); }
            catch (IOException e) { e.printStackTrace(); }
        }
        public void close() {
            closed = true;
            try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        }
    }

    static String serializePlayer(Player p, boolean isSelf, boolean isCurrent) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.name).append('\u0001');
        sb.append(p.charName).append('\u0001');
        sb.append(p.hp).append('\u0001');
        sb.append(p.maxHp).append('\u0001');
        sb.append(p.atk).append('\u0001');
        sb.append(p.matk).append('\u0001');
        sb.append(p.dodgeTokens).append('\u0001');
        sb.append(p.poisonTurns).append('\u0001');
        sb.append(p.burnTurns).append('\u0001');
        sb.append(p.silenceTurns).append('\u0001');
        sb.append(p.energyShieldHp).append('\u0001');
        sb.append(p.doubleAttackLeft).append('\u0001');
        sb.append(p.reviveCount).append('\u0001');
        sb.append(isCurrent ? "1" : "0").append('\u0001');
        sb.append(p.equipment.size()).append('\u0001');
        for (Equipment e : p.equipment) sb.append(e.name).append('\u0002');
        sb.append('\u0001');
        sb.append(p.hand.size()).append('\u0001');
        if (isSelf) {
            for (Card c : p.hand) {
                sb.append(c.name).append('\u0002').append(c.type.name()).append('\u0002')
                  .append(c.value).append('\u0002').append(c.desc).append('\u0003');
            }
        }
        sb.append('\u0001');
        sb.append(p.cooldowns.size()).append('\u0001');
        for (var e : p.cooldowns.entrySet()) sb.append(e.getKey()).append('\u0002').append(e.getValue()).append('\u0002');
        return sb.toString();
    }

    static Player deserializePlayer(String s) {
        String[] f = s.split("\u0001", -1);
        String charName = f[1];
        String key = CharacterRegistry.CHARS.entrySet().stream()
                .filter(e -> e.getValue().name().equals(charName))
                .map(Map.Entry::getKey).findFirst().orElse("1");
        CharacterData cd = CharacterRegistry.CHARS.get(key);
        Player p = new Player(f[0], Integer.parseInt(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5]), cd);
        p.hp = Integer.parseInt(f[2]);
        p.dodgeTokens = Integer.parseInt(f[6]);
        p.poisonTurns = Integer.parseInt(f[7]);
        p.burnTurns = Integer.parseInt(f[8]);
        p.silenceTurns = Integer.parseInt(f[9]);
        p.energyShieldHp = Integer.parseInt(f[10]);
        p.doubleAttackLeft = Integer.parseInt(f[11]);
        p.reviveCount = Integer.parseInt(f[12]);
        int eqc = Integer.parseInt(f[14]);
        if (eqc > 0 && !f[15].isEmpty()) {
            String[] eqs = f[15].split("\u0002");
            for (String eqn : eqs) {
                if (eqn.isEmpty()) continue;
                var t = EquipmentRegistry.TEMPLATES.get(eqn);
                if (t != null) p.equipment.add(new Equipment(t.name(), t.type(), t.owner(), t.desc()));
            }
        }
        int hc = Integer.parseInt(f[16]);
        if (hc > 0 && f.length > 17 && !f[17].isEmpty()) {
            String[] cards = f[17].split("\u0003", -1);
            for (String cs : cards) {
                if (cs.isEmpty()) continue;
                String[] cf = cs.split("\u0002", -1);
                if (cf.length >= 4) {
                    p.hand.add(new Card(cf[0], Card.Type.valueOf(cf[1]), Integer.parseInt(cf[2]), cf[3]));
                }
            }
        }
        int cdc = Integer.parseInt(f[18]);
        if (cdc > 0) {
            String[] cds = f[19].split("\u0002");
            for (int i = 0; i + 1 < cds.length; i += 2) {
                p.cooldowns.put(cds[i], Integer.parseInt(cds[i + 1]));
            }
        }
        return p;
    }

    // 注意：返回带 STATE| 前缀，客户端按 | 分割后 payload 是状态正文
    static String serializeState(GameEngine e, int viewerIdx) {
        StringBuilder sb = new StringBuilder();
        sb.append("STATE|");
        sb.append(e.currentIdx).append('\u0001');
        sb.append(e.turn).append('\u0001');
        sb.append(e.gameOver ? "1" : "0").append('\u0001');
        sb.append(serializePlayer(e.players[0], viewerIdx == 0, e.currentIdx == 0)).append('\u0004');
        sb.append(serializePlayer(e.players[1], viewerIdx == 1, e.currentIdx == 1));
        return sb.toString();
    }

    // ==================== AI ====================
    public static class AIPlayer {
        private final Random rng = new Random();

        public void act(GameEngine e, Runnable afterEachStep) {
            Player me = e.current();
            if (e.gameOver) return;
            for (var sid : me.charData.skills().keySet()) {
                if (me.skillReady(sid)) {
                    String name = me.charData.skills().get(sid).name();
                    if (!Player.DEFENSE_SKILLS.contains(name)) {
                        if (e.useSkill(sid)) { afterEachStep.run(); return; }
                    }
                }
            }
            int bestIdx = -1; int bestScore = -1;
            for (int i = 0; i < me.hand.size(); i++) {
                Card c = me.hand.get(i);
                int score = switch (c.type) {
                    case HEAVY_ATTACK -> 30;
                    case ATTACK -> 10 + c.value * 5;
                    case PHYSICAL -> 5 + me.atk * 3;
                    case MAGIC -> 5 + me.matk * 3;
                    case LIFESTEAL, POISON, BURN, DUEL -> 15;
                    case HEAL, BIG_HEAL -> me.hp < me.maxHp / 2 ? 40 : 5;
                    case DODGE, OMNISHIELD, TRAP -> e.opponent().atk >= 2 ? 20 : 8;
                    case RAGE, DOUBLE_ATTACK, POWER_UP -> 12;
                    case FREEZE, SILENCE, ANESTHETIC -> 18;
                    case EQUIP -> 14;
                    default -> 6;
                };
                if (score > bestScore) { bestScore = score; bestIdx = i; }
            }
            if (bestIdx >= 0 && bestScore > 0) {
                if (e.playCard(bestIdx)) { afterEachStep.run(); return; }
            }
            e.endTurn();
            afterEachStep.run();
        }
    }

    // ==================== 特效 ====================
    static class Effects {
        static void flyDamage(Pane pane, double x, double y, int dmg, boolean crit) {
            Text t = new Text("-" + dmg);
            t.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, crit ? 38 : 28));
            t.setFill(crit ? Color.web("#ffcc00") : Color.web("#ff2e2e"));
            t.setStroke(Color.web("#000000cc"));
            t.setStrokeWidth(1.2);
            t.setLayoutX(x); t.setLayoutY(y);
            t.setEffect(new DropShadow(12, Color.web("#ff0000")));
            pane.getChildren().add(t);
            TranslateTransition tt = new TranslateTransition(Duration.millis(800), t);
            tt.setByY(-80);
            FadeTransition ft = new FadeTransition(Duration.millis(800), t);
            ft.setFromValue(1); ft.setToValue(0);
            ScaleTransition st = new ScaleTransition(Duration.millis(300), t);
            st.setFromX(0.3); st.setFromY(0.3); st.setToX(1); st.setToY(1);
            ParallelTransition pt = new ParallelTransition(tt, ft, st);
            pt.setOnFinished(ev -> pane.getChildren().remove(t));
            pt.play();
        }

        static void cardBurst(Pane pane, Node source) {
            if (source == null) return;
            var bounds = source.localToScene(source.getBoundsInLocal());
            if (bounds == null) return;
            double cx = bounds.getMinX() + bounds.getWidth() / 2;
            double cy = bounds.getMinY() + bounds.getHeight() / 2;
            Circle c = new Circle(cx, cy, 20, Color.web("#ffcc00aa"));
            pane.getChildren().add(c);
            Timeline tl = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(c.radiusProperty(), 20), new KeyValue(c.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(500), new KeyValue(c.radiusProperty(), 120), new KeyValue(c.opacityProperty(), 0.0))
            );
            tl.setOnFinished(e -> pane.getChildren().remove(c));
            tl.play();
        }

        static void shake(Node node) {
            TranslateTransition tt = new TranslateTransition(Duration.millis(50), node);
            tt.setFromX(-6); tt.setToX(6); tt.setCycleCount(6); tt.setAutoReverse(true);
            tt.setOnFinished(e -> node.setTranslateX(0));
            tt.play();
        }

        static void pulse(Node node, Color color) {
            DropShadow ds = new DropShadow(25, color);
            node.setEffect(ds);
            Timeline tl = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(ds.radiusProperty(), 25)),
                new KeyFrame(Duration.millis(600), new KeyValue(ds.radiusProperty(), 0))
            );
            tl.setOnFinished(e -> node.setEffect(null));
            tl.play();
        }

        static void cardPlayAnim(Node card, Runnable onDone) {
            ScaleTransition st = new ScaleTransition(Duration.millis(220), card);
            st.setFromX(1); st.setFromY(1); st.setToX(1.6); st.setToY(1.6);
            FadeTransition ft = new FadeTransition(Duration.millis(220), card);
            ft.setFromValue(1); ft.setToValue(0);
            ParallelTransition pt = new ParallelTransition(st, ft);
            pt.setOnFinished(e -> { if (onDone != null) onDone.run(); });
            pt.play();
        }

        static void cardEnter(Node card) {
            card.setOpacity(0);
            card.setScaleX(0.8); card.setScaleY(0.8);
            FadeTransition ft = new FadeTransition(Duration.millis(220), card);
            ft.setFromValue(0); ft.setToValue(1);
            ScaleTransition st = new ScaleTransition(Duration.millis(220), card);
            st.setFromX(0.8); st.setToX(1);
            st.setFromY(0.8); st.setToY(1);
            new ParallelTransition(ft, st).play();
        }
    }

    // ==================== 应用主类 ====================
    private Stage stage;
    private GameEngine engine;
    private GameMode mode;
    private NetworkPeer netPeer;
    private boolean isHost = false;
    private int localPlayerIdx = 0;
    private AIPlayer ai;
    private boolean aiRunning = false;

    private Pane overlay;
    private BorderPane gameRoot;

    private Label oppNameLbl, oppHpLbl, oppStatLbl, myNameLbl, myHpLbl, myStatLbl;
    private ProgressBar oppHpBar, myHpBar;
    private HBox oppEquipBox, myEquipBox;
    // 修正：技能栏实际为 HBox
    private HBox oppSkillBox, mySkillBox;

    private TextArea logArea;
    private Label turnBanner;

    private String pendingHostChar;
    private String pendingClientChar;
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("火柴杀 · v" + APP_VERSION);
        applyWindowIcon();
        showModeSelect();
    }
   
    /** 加载当前目录 icon.png 作为窗口图标。 */
    private void applyWindowIcon() {
        File iconFile = new File("icon.png");
        if (!iconFile.exists()) {
            System.err.println("[icon] icon.png 不存在于当前目录，跳过窗口图标设置");
            return;
        }
        try (FileInputStream fis = new FileInputStream(iconFile)) {
            Image icon = new Image(fis);
            if (!icon.isError()) {
                stage.getIcons().add(icon);
                System.out.println("[icon] 已加载窗口图标: " + iconFile.getAbsolutePath());
            } else {
                System.err.println("[icon] icon.png 加载失败（格式错误?）");
            }
        } catch (Exception e) {
            System.err.println("[icon] 读取 icon.png 异常: " + e.getMessage());
        }
    }

    // ==================== 模式选择界面 ====================
    private void showModeSelect() {
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        root.setStyle("-fx-background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);");

        Label title = new Label("🔥 火柴杀");
        title.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 48));
        title.setTextFill(Color.web("#f39c12"));
        title.setEffect(new DropShadow(20, Color.web("#f39c12")));
        title.setStyle("-fx-cursor: hand;");
        title.setOnMouseClicked(e -> showAbout());

        Label sub = new Label("选择游戏模式");
        sub.setFont(Font.font("Microsoft YaHei", 18));
        sub.setTextFill(Color.web("#aaa"));

        HBox cards = new HBox(20);
        cards.setAlignment(Pos.CENTER);
        cards.getChildren().addAll(
                modeCard("🤖 人机对战", "挑战 AI 对手", "#27ae60", () -> startLocalGame(GameMode.PVE_AI)),
                modeCard("👥 双人同机", "热座轮流", "#3498db", () -> startLocalGame(GameMode.PVP_LOCAL)),
                modeCard("🌐 创建房间", "局域网主机", "#9b59b6", this::startHostGame),
                modeCard("📡 加入房间", "局域网加入", "#e67e22", this::startClientGame)
        );

        Hyperlink aboutLink = new Hyperlink("关于 / 版本 v" + APP_VERSION);
        aboutLink.setStyle("-fx-text-fill: #8ab4f8; -fx-font-size: 13px; -fx-underline: true; -fx-cursor: hand;");
        aboutLink.setOnAction(e -> showAbout());

        Label footer = new Label("v" + APP_VERSION + "  ·  " + COPYRIGHT_A + "  ·  " + COPYRIGHT_B);
        footer.setStyle("-fx-text-fill: #666; -fx-font-size: 11px;");

        root.getChildren().addAll(title, sub, cards, aboutLink, footer);
        stage.setScene(new Scene(root, 950, 600));
        stage.show();
    }

    private VBox modeCard(String title, String subtitle, String color, Runnable onClick) {
        VBox card = new VBox(10);
        card.setAlignment(Pos.CENTER);
        card.setPrefSize(180, 180);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 15; -fx-cursor: hand;");
        card.setEffect(new DropShadow(15, Color.web(color, 0.6)));

        Label t = new Label(title);
        t.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 18));
        t.setTextFill(Color.WHITE);

        Label s = new Label(subtitle);
        s.setFont(Font.font("Microsoft YaHei", 12));
        s.setTextFill(Color.web("#eee"));

        card.getChildren().addAll(t, s);

        card.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), card);
            st.setToX(1.08); st.setToY(1.08); st.play();
        });
        card.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), card);
            st.setToX(1); st.setToY(1); st.play();
        });
        card.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) onClick.run();
        });
        return card;
    }

    // ==================== 本地游戏 ====================
    private void startLocalGame(GameMode m) {
        mode = m;
        isHost = true;
        localPlayerIdx = 0;
        String c1 = askCharacter("玩家1");
        String c2 = (m == GameMode.PVE_AI) ? randomCharKey() : askCharacter("玩家2");
        startNewEngine(c1, c2);
        if (m == GameMode.PVE_AI) ai = new AIPlayer();
        showGameScreen();
        engine.startTurn();
        updateUI();
        if (m == GameMode.PVE_AI && engine.currentIdx == 1) triggerAI();
    }

    private String randomCharKey() {
        List<String> keys = new ArrayList<>(CharacterRegistry.CHARS.keySet());
        return keys.get(new Random().nextInt(keys.size()));
    }

    // ==================== Host ====================
    private void startHostGame() {
        mode = GameMode.HOST_NET;
        isHost = true;
        localPlayerIdx = 0;

        try {
            ServerSocket server = new ServerSocket(DEFAULT_PORT);
            String ip = "?";
            try {
                var ifaces = NetworkInterface.getNetworkInterfaces();
                outer:
                while (ifaces.hasMoreElements()) {
                    var iface = ifaces.nextElement();
                    if (!iface.isUp() || iface.isLoopback()) continue;
                    var addrs = iface.getInetAddresses();
                    while (addrs.hasMoreElements()) {
                        var a = addrs.nextElement();
                        if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                            ip = a.getHostAddress();
                            break outer;
                        }
                    }
                }
            } catch (Exception ignored) {}

            Alert waitDialog = new Alert(Alert.AlertType.INFORMATION);
            waitDialog.setTitle("等待对手加入");
            waitDialog.setHeaderText("请在另一台电脑上选择 [加入房间]");
            waitDialog.setContentText("IP: " + ip + "\n端口: " + DEFAULT_PORT + "\n\n等待连接...");

            Thread t = new Thread(() -> {
                try {
                    Socket s = server.accept();
                    server.close();
                    netPeer = new NetworkPeer();
                    netPeer.attach(s);
                    netPeer.setListener(new NetworkPeer.Listener() {
                        @Override public void onMessage(String line) { hostHandleMessage(line); }
                        @Override public void onDisconnect(String reason) { log("对手已断开: " + reason); }
                    });
                    Platform.runLater(() -> {
                        waitDialog.close();
                        pendingHostChar = askCharacter("玩家1（你）");
                        netPeer.send("CHAR_REQUEST|" + pendingHostChar);
                    });
                } catch (IOException e) {
                    Platform.runLater(() -> waitDialog.close());
                }
            });
            t.setDaemon(true);
            t.start();

            new Thread(() -> {
                try { Thread.sleep(200); } catch (InterruptedException ignored) {}
                Platform.runLater(waitDialog::showAndWait);
            }).start();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "无法启动服务器: " + e.getMessage()).showAndWait();
        }
    }

    private void hostHandleMessage(String line) {
        String[] parts = line.split("\\|", 2);
        if (parts.length == 0) return;
        String cmd = parts[0];
        String payload = parts.length > 1 ? parts[1] : "";
        switch (cmd) {
            case "CHAR_REPLY" -> {
                engine = new GameEngine(this::log, this::onGameOver);
                engine.init(pendingHostChar, payload);
                showGameScreen();
                engine.startTurn();
                updateUI();
                broadcastState();
            }
            case "PLAY_CARD" -> {
                int idx = Integer.parseInt(payload);
                engine.playCard(idx);
                updateUI();
                broadcastState();
            }
            case "USE_SKILL" -> {
                engine.useSkill(payload);
                updateUI();
                broadcastState();
            }
            case "END_TURN" -> {
                engine.endTurn();
                updateUI();
                broadcastState();
            }
            case "UNEQUIP" -> {
                engine.unequip(Integer.parseInt(payload));
                updateUI();
                broadcastState();
            }
        }
    }

    // ==================== Client ====================
    private void startClientGame() {
        mode = GameMode.CLIENT_NET;
        isHost = false;
        localPlayerIdx = 1;

        TextInputDialog ipDialog = new TextInputDialog("127.0.0.1");
        ipDialog.setTitle("加入房间");
        ipDialog.setHeaderText("输入主机 IP 地址");
        ipDialog.setContentText("IP:");
        String ip = ipDialog.showAndWait().orElse(null);
        if (ip == null) { showModeSelect(); return; }

        try {
            Socket s = new Socket(ip, DEFAULT_PORT);
            netPeer = new NetworkPeer();
            netPeer.attach(s);
            netPeer.setListener(new NetworkPeer.Listener() {
                @Override public void onMessage(String line) { clientHandleMessage(line); }
                @Override public void onDisconnect(String reason) { log("与主机断开: " + reason); }
            });
            log("已连接到 " + ip + ":" + DEFAULT_PORT + "，等待主机选择角色...");
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "连接失败: " + e.getMessage()).showAndWait();
            showModeSelect();
        }
    }

    private void clientHandleMessage(String line) {
        String[] parts = line.split("\\|", 2);
        if (parts.length == 0) return;
        String cmd = parts[0];
        String payload = parts.length > 1 ? parts[1] : "";
        switch (cmd) {
            case "CHAR_REQUEST" -> Platform.runLater(() -> {
                pendingClientChar = askCharacter("玩家2（你）");
                netPeer.send("CHAR_REPLY|" + pendingClientChar);
            });
            case "STATE" -> Platform.runLater(() -> applyNetworkState(payload));
        }
    }

    private void applyNetworkState(String payload) {
        String[] fields = payload.split("\u0001", -1);
        if (fields.length < 5) return;
        if (engine == null) engine = new GameEngine(this::log, this::onGameOver);
        engine.currentIdx = Integer.parseInt(fields[0]);
        engine.turn = Integer.parseInt(fields[1]);
        engine.gameOver = "1".equals(fields[2]);
        Player p0 = deserializePlayer(fields[3]);
        Player p1 = deserializePlayer(fields[4]);
        engine.players = new Player[]{p0, p1};
        updateUI();
    }

    private void broadcastState() {
        if (netPeer == null || mode != GameMode.HOST_NET) return;
        String state = serializeState(engine, 1);
        netPeer.send(state);
    }

    // ==================== 角色选择 ====================
    private String askCharacter(String who) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(who + " 选择角色");
        dialog.setHeaderText(who + " 请选择角色");

        ListView<String> list = new ListView<>();
        Map<String, String> map = new LinkedHashMap<>();
        for (var e : CharacterRegistry.CHARS.entrySet()) {
            var c = e.getValue();
            String skills = c.skills().values().stream()
                    .map(s -> s.name() + "(CD" + s.cd() + ")")
                    .collect(Collectors.joining(", "));
            String label = String.format("%s · HP%d / ATK%d / MATK%d  [%s]  %s",
                    c.name(), c.hp(), c.atk(), c.matk(), c.desc(), skills);
            list.getItems().add(label);
            map.put(label, e.getKey());
        }
        list.setPrefHeight(450);
        list.getSelectionModel().select(0);

        dialog.getDialogPane().setContent(new ScrollPane(list));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setPrefWidth(900);

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String sel = list.getSelectionModel().getSelectedItem();
                return map.get(sel);
            }
            return null;
        });
        return dialog.showAndWait().orElse("1");
    }

    private void startNewEngine(String k1, String k2) {
        engine = new GameEngine(this::log, this::onGameOver);
        engine.init(k1, k2);
    }

    // ==================== 主游戏界面 ====================
    private void showGameScreen() {
        gameRoot = new BorderPane();
        gameRoot.setStyle("-fx-background: linear-gradient(135deg, #0f0c29 0%, #302b63 50%, #24243e 100%);");

        VBox topPanel = buildPlayerPanel(true);
        VBox topWrap = new VBox(topPanel);
        topWrap.setPadding(new Insets(10));
        topWrap.setAlignment(Pos.CENTER);
        gameRoot.setTop(topWrap);

        VBox center = new VBox(5);
        center.setPadding(new Insets(5, 20, 5, 20));
        turnBanner = new Label("回合 1");
        turnBanner.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 18));
        turnBanner.setTextFill(Color.web("#f39c12"));
        turnBanner.setAlignment(Pos.CENTER);
        turnBanner.setMaxWidth(Double.MAX_VALUE);
        turnBanner.setStyle("-fx-background-color: #00000055; -fx-background-radius: 8; -fx-padding: 4;");
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setPrefHeight(160);
        logArea.setStyle("-fx-control-inner-background: #1a1a2e; -fx-text-fill: #eee; -fx-font-family: 'Consolas'; -fx-font-size: 11px;");
        center.getChildren().addAll(turnBanner, logArea);
        gameRoot.setCenter(center);

        VBox myPanel = buildPlayerPanel(false);
        VBox myHandBox = new VBox(5);
        myHandBox.setId("myHandBox");
        myHandBox.setPadding(new Insets(5, 20, 5, 20));

        HBox actionBar = new HBox(10);
        actionBar.setAlignment(Pos.CENTER);
        actionBar.setPadding(new Insets(5, 0, 10, 0));
        Button skillBtn = stylizedButton("技能", "#9b59b6", this::onSkillClick);
        Button equipBtn = stylizedButton("查看装备", "#16a085", this::onViewEquip);
        Button unequipBtn = stylizedButton("卸下装备", "#e67e22", this::onUnequipClick);
        Button endBtn = stylizedButton("结束回合", "#27ae60", this::onEndTurnClick);
        actionBar.getChildren().addAll(skillBtn, equipBtn, unequipBtn, endBtn);

        VBox bottom = new VBox(myPanel, myHandBox, actionBar);
        gameRoot.setBottom(bottom);

        StackPane stack = new StackPane(gameRoot);
        overlay = new Pane();
        overlay.setMouseTransparent(true);
        stack.getChildren().add(overlay);

        stage.setScene(new Scene(stack, 1100, 850));
        stage.show();
    }

    private Button stylizedButton(String text, String color, Runnable action) {
        Button b = new Button(text);
        b.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 13));
        b.setTextFill(Color.WHITE);
        b.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 8; -fx-padding: 8 18; -fx-cursor: hand;");
        b.setOnAction(e -> { if (!isMyTurn()) return; action.run(); });
        b.setOnMouseEntered(e -> b.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 8; -fx-padding: 8 18; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, " + color + ", 12, 0.6, 0, 0);"));
        b.setOnMouseExited(e -> b.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 8; -fx-padding: 8 18; -fx-cursor: hand;"));
        return b;
    }

    private VBox buildPlayerPanel(boolean isOpp) {
        VBox panel = new VBox(5);
        panel.setStyle("-fx-background-color: " + (isOpp ? "#e74c3c33" : "#3498db33")
                + "; -fx-background-radius: 12; -fx-padding: 10; -fx-border-color: "
                + (isOpp ? "#e74c3c88" : "#3498db88") + "; -fx-border-radius: 12;");
        panel.setMaxWidth(900);

        HBox top = new HBox(15);
        top.setAlignment(Pos.CENTER_LEFT);

        Label nameLbl = new Label("--");
        nameLbl.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 16));
        nameLbl.setTextFill(Color.WHITE);
        nameLbl.setMinWidth(180);

        ProgressBar hpBar = new ProgressBar(1.0);
        hpBar.setPrefWidth(260);
        hpBar.setStyle("-fx-accent: " + (isOpp ? "#e74c3c" : "#27ae60") + ";");

        Label hpLbl = new Label("--/--");
        hpLbl.setFont(Font.font("Microsoft YaHei", 14));
        hpLbl.setTextFill(Color.WHITE);

        Label statLbl = new Label("");
        statLbl.setFont(Font.font("Microsoft YaHei", 12));
        statLbl.setTextFill(Color.web("#ccc"));

        top.getChildren().addAll(nameLbl, hpBar, hpLbl, statLbl);

        HBox equipBox = new HBox(5);
        HBox skillBox = new HBox(5);
        panel.getChildren().addAll(top, equipBox, skillBox);

        if (isOpp) {
            oppNameLbl = nameLbl; oppHpBar = hpBar; oppHpLbl = hpLbl; oppStatLbl = statLbl;
            oppEquipBox = equipBox; oppSkillBox = skillBox;
        } else {
            myNameLbl = nameLbl; myHpBar = hpBar; myHpLbl = hpLbl; myStatLbl = statLbl;
            myEquipBox = equipBox; mySkillBox = skillBox;
        }
        return panel;
    }

    // ==================== UI 更新 ====================
    private boolean isMyTurn() {
        if (engine == null || engine.gameOver) return false;
        return switch (mode) {
            case PVP_LOCAL -> true;
            case PVE_AI -> engine.currentIdx == 0;
            case HOST_NET -> engine.currentIdx == 0;
            case CLIENT_NET -> engine.currentIdx == 1;
        };
    }

    private void updateUI() {
        if (engine == null || engine.players == null) return;
        Player me = engine.players[localPlayerIdx];
        Player foe = engine.players[1 - localPlayerIdx];
        Player cur = engine.current();

        updatePanel(oppNameLbl, oppHpBar, oppHpLbl, oppStatLbl, oppEquipBox, oppSkillBox,
                foe, engine.currentIdx == 1 - localPlayerIdx);
        updatePanel(myNameLbl, myHpBar, myHpLbl, myStatLbl, myEquipBox, mySkillBox,
                me, engine.currentIdx == localPlayerIdx);
        turnBanner.setText("回合 " + engine.turn + " — " + cur.name + " 行动");

        VBox myHandBox = (VBox) gameRoot.lookup("#myHandBox");
        if (myHandBox == null) return;
        myHandBox.getChildren().clear();

        if (mode == GameMode.PVP_LOCAL && engine.currentIdx != localPlayerIdx) {
            localPlayerIdx = engine.currentIdx;
            updateUI();
            return;
        }

        for (int i = 0; i < me.hand.size(); i++) {
            myHandBox.getChildren().add(buildHandRow(me, i));
        }
    }

    private void updatePanel(Label name, ProgressBar bar, Label hpLbl, Label stat,
                             HBox equipBox, HBox skillBox, Player p, boolean isCurrent) {
        if (name == null) return;
        String prefix = isCurrent ? "▶ " : "  ";
        name.setText(prefix + p.name + " · " + p.charName);
        bar.setProgress((double) p.hp / Math.max(1, p.maxHp));
        hpLbl.setText(p.hp + "/" + p.maxHp);
        stat.setText(String.format("ATK %d  MATK %d  护盾 %d", p.atk, p.matk, p.dodgeTokens));

        equipBox.getChildren().clear();
        for (Equipment eq : p.equipment) {
            Label el = new Label("⚙ " + eq.name);
            el.setFont(Font.font("Microsoft YaHei", 11));
            el.setStyle("-fx-background-color: #34495e; -fx-text-fill: #ecf0f1; -fx-background-radius: 4; -fx-padding: 2 6;");
            Tooltip.install(el, new Tooltip(eq.desc));
            equipBox.getChildren().add(el);
        }

        skillBox.getChildren().clear();
        for (var e : p.charData.skills().entrySet()) {
            String sid = e.getKey();
            var sk = e.getValue();
            int cd = p.cooldowns.getOrDefault(sid, 0);
            Label sl = new Label("✦ " + sk.name() + (cd > 0 ? " (" + cd + ")" : ""));
            sl.setFont(Font.font("Microsoft YaHei", 11));
            sl.setStyle("-fx-background-color: " + (cd > 0 ? "#555" : "#8e44ad")
                    + "; -fx-text-fill: " + (cd > 0 ? "#aaa" : "white") + "; -fx-background-radius: 4; -fx-padding: 2 8;");
            skillBox.getChildren().add(sl);
        }
    }

    private Node buildHandRow(Player me, int idx) {
        Card c = me.hand.get(idx);
        VBox card = new VBox(4);
        card.setAlignment(Pos.TOP_LEFT);
        card.setPrefSize(160, 120);
        card.setPadding(new Insets(8));
        card.setBackground(cardBackground(c.type));
        card.setBorder(cardBorder(c.type, false));
        card.setEffect(new DropShadow(8, Color.web("#00000099")));
        card.setStyle("-fx-cursor: hand;");

        Label icon = new Label(iconFor(c.type));
        icon.setFont(Font.font("Segoe UI Emoji", 30));
        icon.setTextFill(Color.WHITE);
        icon.setEffect(new DropShadow(4, Color.web("#00000088")));

        Label name = new Label(c.name);
        name.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 13));
        name.setTextFill(Color.WHITE);
        name.setWrapText(true);
        name.setEffect(new DropShadow(2, Color.web("#000000aa")));

        Label desc = new Label(c.desc);
        desc.setFont(Font.font("Microsoft YaHei", 10));
        desc.setTextFill(Color.web("#ffffffcc"));
        desc.setWrapText(true);

        card.getChildren().addAll(icon, name, desc);
        Tooltip.install(card, new Tooltip(c.desc));

        card.setOnMouseEntered(e -> {
            card.setTranslateY(-8);
            card.setBorder(cardBorder(c.type, true));
            card.setEffect(new DropShadow(20, Color.web(colorsFor(c.type)[0])));
        });
        card.setOnMouseExited(e -> {
            card.setTranslateY(0);
            card.setBorder(cardBorder(c.type, false));
            card.setEffect(new DropShadow(8, Color.web("#00000099")));
        });
        card.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                if (!isMyTurn()) { log("⏳ 还没轮到你"); return; }
                Effects.cardPlayAnim(card, () -> {});
                onPlayCard(idx);
            }
        });
        Effects.cardEnter(card);
        return card;
    }

    // ==================== 玩家操作 ====================
    private void onPlayCard(int idx) {
        if (!isMyTurn()) return;

        // 客户端：只发命令，等主机广播状态
        if (mode == GameMode.CLIENT_NET) {
            if (netPeer != null) netPeer.send("PLAY_CARD|" + idx);
            return;
        }

        int before = engine.opponent().hp;
        boolean ok = engine.playCard(idx);
        if (!ok) { updateUI(); return; }
        int after = engine.opponent().hp;
        int dmg = before - after;
        if (dmg > 0) {
            double x = 550 + Math.random() * 200 - 100;
            double y = 150;
            Effects.flyDamage(overlay, x, y, dmg, dmg >= 3);
            if (oppHpBar != null) Effects.pulse(oppHpBar, Color.web("#ff3333"));
            if (oppNameLbl != null) Effects.shake(oppNameLbl);
        }
        updateUI();
        broadcastState();
        if (mode == GameMode.PVE_AI) checkAI();
    }

    private void onSkillClick() {
        if (!isMyTurn()) return;
        Player me = engine.current();
        List<String> options = new ArrayList<>();
        Map<String, String> map = new LinkedHashMap<>();
        for (var e : me.charData.skills().entrySet()) {
            String sid = e.getKey(); var sk = e.getValue();
            if (me.skillReady(sid) && !Player.DEFENSE_SKILLS.contains(sk.name())) {
                String lbl = sid + ". " + sk.name() + " (CD" + sk.cd() + ")";
                options.add(lbl);
                map.put(lbl, sid);
            }
        }
        if (options.isEmpty()) { log("⚠ 没有可用技能"); return; }
        ChoiceDialog<String> d = new ChoiceDialog<>(options.get(0), options);
        d.setTitle("使用技能"); d.setHeaderText("选择技能"); d.setContentText("技能:");
        d.showAndWait().ifPresent(sel -> {
            String sid = map.get(sel);
            if (mode == GameMode.CLIENT_NET) {
                if (netPeer != null) netPeer.send("USE_SKILL|" + sid);
                return;
            }
            if (engine.useSkill(sid)) {
                updateUI();
                broadcastState();
                if (mode == GameMode.PVE_AI) checkAI();
            }
        });
    }

    private void onViewEquip() {
        Player me = engine.current();
        StringBuilder sb = new StringBuilder("【" + me.name + "】装备:\n\n");
        if (me.equipment.isEmpty()) sb.append("无装备");
        else for (Equipment eq : me.equipment)
            sb.append("• ").append(eq.name).append(" (").append(eq.type.label).append(")\n  ").append(eq.desc).append("\n");
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("查看装备"); a.setHeaderText(null);
        TextArea ta = new TextArea(sb.toString());
        ta.setEditable(false); ta.setPrefRowCount(15); ta.setPrefColumnCount(40);
        a.getDialogPane().setContent(ta);
        a.showAndWait();
    }

    private void onUnequipClick() {
        Player me = engine.current();
        if (me.equipment.isEmpty()) { log("⚠ 无装备"); return; }
        List<String> opts = new ArrayList<>();
        for (int i = 0; i < me.equipment.size(); i++) opts.add((i + 1) + ". " + me.equipment.get(i).name);
        ChoiceDialog<String> d = new ChoiceDialog<>(opts.get(0), opts);
        d.setTitle("卸下装备"); d.setHeaderText("选择装备"); d.setContentText("装备:");
        d.showAndWait().ifPresent(sel -> {
            int idx = Integer.parseInt(sel.split("\\.")[0].trim()) - 1;
            if (mode == GameMode.CLIENT_NET) {
                if (netPeer != null) netPeer.send("UNEQUIP|" + idx);
                return;
            }
            engine.unequip(idx);
            updateUI();
            broadcastState();
        });
    }

    private void onEndTurnClick() {
        if (!isMyTurn()) return;
        if (mode == GameMode.CLIENT_NET) {
            if (netPeer != null) netPeer.send("END_TURN");
            return;
        }
        engine.endTurn();
        localPlayerIdx = engine.currentIdx;
        updateUI();
        broadcastState();
        if (mode == GameMode.PVE_AI) checkAI();
    }

    private void checkAI() {
        if (mode == GameMode.PVE_AI && engine.currentIdx == 1 && !engine.gameOver && !aiRunning) {
            triggerAI();
        }
    }

    private void triggerAI() {
        if (aiRunning) return;
        aiRunning = true;
        new Thread(() -> {
            try {
                Thread.sleep(600);
                Platform.runLater(() -> {
                    ai.act(engine, this::updateUI);
                    aiRunning = false;
                    if (engine.currentIdx == 1 && !engine.gameOver) triggerAI();
                });
            } catch (InterruptedException e) { aiRunning = false; }
        }).start();
    }

    // ==================== 日志 & 结束 ====================
    private void log(String msg) {
        Platform.runLater(() -> {
            if (logArea != null) {
                logArea.appendText(msg + "\n");
                logArea.setScrollTop(Double.MAX_VALUE);
            }
            System.out.println(msg);
        });
    }

    private void onGameOver(Player dead) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("游戏结束");
            a.setHeaderText(dead.name + " 阵亡！");
            a.setContentText("游戏结束");
            a.showAndWait();
            if (netPeer != null) netPeer.close();
            stage.close();
        });
    }

    // ==================== 关于 ====================
    private void showAbout() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("关于 火柴杀");
        dialog.setHeaderText("🔥 火柴杀 · Matchstick Kill");

        VBox content = new VBox(14);
        content.setPadding(new Insets(20));
        content.setPrefWidth(560);
        content.setStyle("-fx-background-color: #1a1a2e;");

        Label ver = new Label("版本  v" + APP_VERSION);
        ver.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 18));
        ver.setTextFill(Color.web("#f39c12"));

        Label copy = new Label(COPYRIGHT_A + "\n" + COPYRIGHT_B);
        copy.setFont(Font.font("Microsoft YaHei", 12));
        copy.setTextFill(Color.web("#ccc"));
        copy.setWrapText(true);

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #444;");

        Label ghTitle = new Label("开源仓库");
        ghTitle.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 14));
        ghTitle.setTextFill(Color.WHITE);

        Hyperlink pyLink = new Hyperlink(GITHUB_PYTHON);
        pyLink.setStyle("-fx-text-fill: #8ab4f8; -fx-font-size: 12px;");
        Tooltip.install(pyLink, new Tooltip("Python 版"));
        pyLink.setOnAction(e -> openUrl(GITHUB_PYTHON));

        Hyperlink javaLink = new Hyperlink(GITHUB_JAVA);
        javaLink.setStyle("-fx-text-fill: #8ab4f8; -fx-font-size: 12px;");
        Tooltip.install(javaLink, new Tooltip("Java 版"));
        javaLink.setOnAction(e -> openUrl(GITHUB_JAVA));

        Label pyNote = new Label("Python 版 → " + GITHUB_PYTHON);
        pyNote.setStyle("-fx-text-fill: #888; -fx-font-size: 11px;");
        Label javaNote = new Label("Java 版  → " + GITHUB_JAVA);
        javaNote.setStyle("-fx-text-fill: #888; -fx-font-size: 11px;");

        Label tip = new Label("提示：若链接无法在原生镜像中打开浏览器，请手动复制上方地址。");
        tip.setStyle("-fx-text-fill: #777; -fx-font-size: 11px; -fx-font-style: italic;");
        tip.setWrapText(true);

        Label thanks = new Label("基于 JavaFX  ·  GraalVM Native Image AOT 编译");
        thanks.setStyle("-fx-text-fill: #666; -fx-font-size: 11px;");

        content.getChildren().addAll(
                ver, copy, sep,
                ghTitle, pyLink, pyNote, javaLink, javaNote,
                tip, thanks
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void openUrl(String url) {
        try {
            getHostServices().showDocument(url);
        } catch (Throwable t) {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("打开链接");
            a.setHeaderText("请手动复制地址到浏览器");
            TextField tf = new TextField(url);
            tf.setEditable(false);
            tf.setPrefWidth(480);
            a.getDialogPane().setContent(tf);
            a.showAndWait();
        }
    }
}