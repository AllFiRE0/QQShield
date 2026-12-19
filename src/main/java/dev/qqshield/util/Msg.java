/*     */ package dev.qqshield.util;
/*     */ 
/*     */ import java.util.HashMap;
/*     */ import java.util.Map;
/*     */ import net.kyori.adventure.text.Component;
/*     */ import net.kyori.adventure.text.minimessage.MiniMessage;
/*     */ import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public final class Msg
/*     */ {
/*  18 */   private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
/*  19 */     .character('&')
/*  20 */     .hexColors()
/*  21 */     .useUnusualXRepeatedCharacterHexFormat()
/*  22 */     .build();
/*     */   
/*     */   private static MiniMessage mini() {
/*     */     try {
/*  26 */       return MiniMessage.miniMessage();
/*  27 */     } catch (Throwable ignored) {
/*  28 */       return null;
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public static Component color(String s) {
/*  36 */     if (s == null || s.isEmpty()) {
/*  37 */       return (Component)Component.empty();
/*     */     }
/*     */ 
/*     */     
/*  41 */     String raw = s.replace("\\n", "\n");
/*  42 */     if (looksLikeMini(raw)) {
/*  43 */       MiniMessage mm = mini();
/*  44 */       if (mm != null) {
/*     */         try {
/*  46 */           return mm.deserialize(legacyToMini(protectHex(raw, true)));
/*  47 */         } catch (Throwable throwable) {}
/*     */       }
/*     */     } 
/*     */     
/*  51 */     return (Component)LEGACY.deserialize(Colors.toLegacy(protectHex(raw, false)));
/*     */   }
/*     */   
/*     */   public static String toLegacy(Component c) {
/*  55 */     return LEGACY.serialize(c);
/*     */   }
/*     */   
/*  58 */   private static final String[] MINI_MARKERS = new String[] { "<gradient", "<rainbow", "<color:", "<#", "<hover:", "<click:", "</", "<transition", "<key:", "<lang:", "<newline", "<br>", "<bold", "<italic", "<underlined", "<strikethrough", "<obfuscated", "<reset>", "<reset:" };
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private static boolean looksLikeMini(String s) {
/*  66 */     for (String marker : MINI_MARKERS) {
/*  67 */       if (s.contains(marker)) {
/*  68 */         return true;
/*     */       }
/*     */     } 
/*  71 */     return false;
/*     */   }
/*     */   
/*  74 */   private static final Map<Character, String> CODE_MAP = new HashMap<>();
/*     */   
/*     */   static {
/*  77 */     CODE_MAP.put(Character.valueOf('0'), "<black>");
/*  78 */     CODE_MAP.put(Character.valueOf('1'), "<dark_blue>");
/*  79 */     CODE_MAP.put(Character.valueOf('2'), "<dark_green>");
/*  80 */     CODE_MAP.put(Character.valueOf('3'), "<dark_aqua>");
/*  81 */     CODE_MAP.put(Character.valueOf('4'), "<dark_red>");
/*  82 */     CODE_MAP.put(Character.valueOf('5'), "<dark_purple>");
/*  83 */     CODE_MAP.put(Character.valueOf('6'), "<gold>");
/*  84 */     CODE_MAP.put(Character.valueOf('7'), "<gray>");
/*  85 */     CODE_MAP.put(Character.valueOf('8'), "<dark_gray>");
/*  86 */     CODE_MAP.put(Character.valueOf('9'), "<blue>");
/*  87 */     CODE_MAP.put(Character.valueOf('a'), "<green>");
/*  88 */     CODE_MAP.put(Character.valueOf('b'), "<aqua>");
/*  89 */     CODE_MAP.put(Character.valueOf('c'), "<red>");
/*  90 */     CODE_MAP.put(Character.valueOf('d'), "<light_purple>");
/*  91 */     CODE_MAP.put(Character.valueOf('e'), "<yellow>");
/*  92 */     CODE_MAP.put(Character.valueOf('f'), "<white>");
/*  93 */     CODE_MAP.put(Character.valueOf('k'), "<obfuscated>");
/*  94 */     CODE_MAP.put(Character.valueOf('l'), "<bold>");
/*  95 */     CODE_MAP.put(Character.valueOf('m'), "<strikethrough>");
/*  96 */     CODE_MAP.put(Character.valueOf('n'), "<underlined>");
/*  97 */     CODE_MAP.put(Character.valueOf('o'), "<italic>");
/*  98 */     CODE_MAP.put(Character.valueOf('r'), "<reset>");
/*     */   }
/*     */   
/*     */   private static boolean isHex(String s) {
/* 102 */     if (s.length() != 6) {
/* 103 */       return false;
/*     */     }
/* 105 */     for (int i = 0; i < 6; i++) {
/* 106 */       char c = s.charAt(i);
/* 107 */       if ((c < '0' || c > '9') && (c < 'A' || c > 'F') && (c < 'a' || c > 'f')) {
/* 108 */         return false;
/*     */       }
/*     */     } 
/* 111 */     return true;
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private static String protectHex(String s, boolean mini) {
/* 120 */     StringBuilder sb = new StringBuilder(s.length() + 16);
/* 121 */     int i = 0;
/* 122 */     int n = s.length();
/* 123 */     while (i < n) {
/* 124 */       char c = s.charAt(i);
/* 125 */       if (c == '<') {
/* 126 */         int end = s.indexOf('>', i);
/* 127 */         if (end < 0) {
/* 128 */           sb.append(s, i, n);
/*     */           break;
/*     */         } 
/* 131 */         sb.append(s, i, end + 1);
/* 132 */         i = end + 1;
/*     */         continue;
/*     */       } 
/* 135 */       if (c == '&' && i + 8 <= n && s.charAt(i + 1) == '#') {
/* 136 */         String hex = s.substring(i + 2, i + 8);
/* 137 */         if (isHex(hex)) {
/* 138 */           sb.append(mini ? ("<#" + hex + ">") : ("&#" + hex));
/* 139 */           i += 8;
/*     */           continue;
/*     */         } 
/*     */       } 
/* 143 */       if (c == '#' && i + 7 <= n) {
/* 144 */         String hex = s.substring(i + 1, i + 7);
/* 145 */         if (isHex(hex)) {
/* 146 */           sb.append(mini ? ("<#" + hex + ">") : ("&#" + hex));
/* 147 */           i += 7;
/*     */           continue;
/*     */         } 
/*     */       } 
/* 151 */       sb.append(c);
/* 152 */       i++;
/*     */     } 
/* 154 */     return sb.toString();
/*     */   }
/*     */   
/*     */   private static String legacyToMini(String s) {
/* 158 */     StringBuilder sb = new StringBuilder(s.length() + 32);
/* 159 */     int i = 0;
/* 160 */     int n = s.length();
/* 161 */     while (i < n) {
/* 162 */       char c = s.charAt(i);
/* 163 */       if (c == '<') {
/* 164 */         int end = s.indexOf('>', i);
/* 165 */         if (end < 0) {
/* 166 */           sb.append(s, i, n);
/*     */           break;
/*     */         } 
/* 169 */         sb.append(s, i, end + 1);
/* 170 */         i = end + 1;
/*     */         continue;
/*     */       } 
/* 173 */       if (c == '&' && i + 1 < n) {
/* 174 */         char code = s.charAt(i + 1);
/* 175 */         if ((code == 'x' || code == 'X') && i + 14 <= n && s.charAt(i + 2) == '&') {
/* 176 */           StringBuilder hex = new StringBuilder(6);
/* 177 */           int j = i + 2;
/* 178 */           boolean ok = true;
/* 179 */           for (int k = 0; k < 6; k++) {
/* 180 */             if (j + 1 < n && s.charAt(j) == '&' && isHexChar(s.charAt(j + 1))) {
/* 181 */               hex.append(s.charAt(j + 1));
/* 182 */               j += 2;
/*     */             } else {
/* 184 */               ok = false;
/*     */               break;
/*     */             } 
/*     */           } 
/* 188 */           if (ok) {
/* 189 */             sb.append("<#").append(hex).append(">");
/* 190 */             i = j;
/*     */             continue;
/*     */           } 
/*     */         } 
/* 194 */         if (code == '#' && i + 8 <= n) {
/* 195 */           String hex = s.substring(i + 2, i + 8);
/* 196 */           if (isHex(hex)) {
/* 197 */             sb.append("<#").append(hex).append(">");
/* 198 */             i += 8;
/*     */             continue;
/*     */           } 
/*     */         } 
/* 202 */         String tag = CODE_MAP.get(Character.valueOf(Character.toLowerCase(code)));
/* 203 */         if (tag != null) {
/* 204 */           sb.append(tag);
/* 205 */           i += 2;
/*     */           continue;
/*     */         } 
/*     */       } 
/* 209 */       if (c == '#' && i + 7 <= n) {
/* 210 */         String hex = s.substring(i + 1, i + 7);
/* 211 */         if (isHex(hex)) {
/* 212 */           sb.append("<#").append(hex).append(">");
/* 213 */           i += 7;
/*     */           continue;
/*     */         } 
/*     */       } 
/* 217 */       sb.append(c);
/* 218 */       i++;
/*     */     } 
/* 220 */     return sb.toString();
/*     */   }
/*     */   
/*     */   private static boolean isHexChar(char c) {
/* 224 */     return ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'F') || (c >= 'a' && c <= 'f'));
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\Msg.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */