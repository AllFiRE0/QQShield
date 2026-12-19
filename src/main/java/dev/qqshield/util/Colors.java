/*     */ package dev.qqshield.util;
/*     */ 
/*     */ import java.util.HashMap;
/*     */ import java.util.Locale;
/*     */ import java.util.Map;
/*     */ import java.util.regex.Matcher;
/*     */ import java.util.regex.Pattern;
/*     */ import org.bukkit.Color;
/*     */ import org.bukkit.boss.BarColor;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public final class Colors
/*     */ {
/*  21 */   private static final Map<String, Integer> NAMES = new HashMap<>();
/*  22 */   private static final Pattern TOKEN = Pattern.compile("&#([0-9A-Fa-f]{6})|\\{[ \\t#]*([0-9A-Fa-f]{6})[ \\t]*(>)?\\}|\\{[ \\t#]*([A-Za-z]+)[ \\t]*(>)?\\}|\\[[ \\t#]*([0-9A-Fa-f]{6})[ \\t]*\\]|\\[[ \\t#]*([A-Za-z]+)[ \\t]*\\]|<[ \\t#]*([0-9A-Fa-f]{6})[ \\t]*>|<[ \\t#]*([A-Za-z]+)[ \\t]*>|<color:#([0-9A-Fa-f]{6})>|#[A-Za-z]+");
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   static {
/*  37 */     put("aliceblue", 15792383); put("antiquewhite", 16444375); put("aqua", 65535);
/*  38 */     put("aquamarine", 8388564); put("azure", 15794175); put("beige", 16119260);
/*  39 */     put("bisque", 16770244); put("black", 0); put("blanchedalmond", 16772045);
/*  40 */     put("blue", 255); put("blueviolet", 9055202); put("brown", 10824234);
/*  41 */     put("burlywood", 14596231); put("cadetblue", 6266528); put("chartreuse", 8388352);
/*  42 */     put("chocolate", 13789470); put("coral", 16744272); put("cornflowerblue", 6591981);
/*  43 */     put("cornsilk", 16775388); put("crimson", 14423100); put("cyan", 65535);
/*  44 */     put("darkblue", 139); put("darkcyan", 35723); put("darkgoldenrod", 12092939);
/*  45 */     put("darkgray", 11119017); put("darkgreen", 25600); put("darkgrey", 11119017);
/*  46 */     put("darkkhaki", 12433259); put("darkmagenta", 9109643); put("darkolivegreen", 5597999);
/*  47 */     put("darkorange", 16747520); put("darkorchid", 10040012); put("darkred", 9109504);
/*  48 */     put("darksalmon", 15308410); put("darkseagreen", 9419919); put("darkslateblue", 4734347);
/*  49 */     put("darkslategray", 3100495); put("darkslategrey", 3100495); put("darkturquoise", 52945);
/*  50 */     put("darkviolet", 9699539); put("deeppink", 16716947); put("deepskyblue", 49151);
/*  51 */     put("dimgray", 6908265); put("dimgrey", 6908265); put("dodgerblue", 2003199);
/*  52 */     put("firebrick", 11674146); put("floralwhite", 16775920); put("forestgreen", 2263842);
/*  53 */     put("fuchsia", 16711935); put("gainsboro", 14474460); put("ghostwhite", 16316671);
/*  54 */     put("gold", 16766720); put("goldenrod", 14329120); put("gray", 8421504);
/*  55 */     put("green", 32768); put("greenyellow", 11403055); put("grey", 8421504);
/*  56 */     put("honeydew", 15794160); put("hotpink", 16738740); put("indianred", 13458524);
/*  57 */     put("indigo", 4915330); put("ivory", 16777200); put("khaki", 15787660);
/*  58 */     put("lavender", 15132410); put("lavenderblush", 16773365); put("lawngreen", 8190976);
/*  59 */     put("lemonchiffon", 16775885); put("lightblue", 11393254); put("lightcoral", 15761536);
/*  60 */     put("lightcyan", 14745599); put("lightgoldenrodyellow", 16448210); put("lightgray", 13882323);
/*  61 */     put("lightgreen", 9498256); put("lightgrey", 13882323); put("lightpink", 16758465);
/*  62 */     put("lightsalmon", 16752762); put("lightseagreen", 2142890); put("lightskyblue", 8900346);
/*  63 */     put("lightslategray", 7833753); put("lightslategrey", 7833753); put("lightsteelblue", 11584734);
/*  64 */     put("lightyellow", 16777184); put("lime", 65280); put("limegreen", 3329330);
/*  65 */     put("linen", 16445670); put("magenta", 16711935); put("maroon", 8388608);
/*  66 */     put("mediumaquamarine", 6737322); put("mediumblue", 205); put("mediumorchid", 12211667);
/*  67 */     put("mediumpurple", 9662683); put("mediumseagreen", 3978097); put("mediumslateblue", 8087790);
/*  68 */     put("mediumspringgreen", 64154); put("mediumturquoise", 4772300); put("mediumvioletred", 13047173);
/*  69 */     put("midnightblue", 1644912); put("mintcream", 16121850); put("mistyrose", 16770273);
/*  70 */     put("moccasin", 16770229); put("navajowhite", 16768685); put("navy", 128);
/*  71 */     put("oldlace", 16643558); put("olive", 8421376); put("olivedrab", 7048739);
/*  72 */     put("orange", 16753920); put("orangered", 16729344); put("orchid", 14315734);
/*  73 */     put("palegoldenrod", 15657130); put("palegreen", 10025880); put("paleturquoise", 11529966);
/*  74 */     put("palevioletred", 14381203); put("papayawhip", 16773077); put("peachpuff", 16767673);
/*  75 */     put("peru", 13468991); put("pink", 16761035); put("plum", 14524637);
/*  76 */     put("powderblue", 11591910); put("purple", 8388736); put("rebeccapurple", 6697881);
/*  77 */     put("red", 16711680); put("rosybrown", 12357519); put("royalblue", 4286945);
/*  78 */     put("saddlebrown", 9127187); put("salmon", 16416882); put("sandybrown", 16032864);
/*  79 */     put("seagreen", 3050327); put("seashell", 16774638); put("sienna", 10506797);
/*  80 */     put("silver", 12632256); put("skyblue", 8900331); put("slategray", 7372944);
/*  81 */     put("slategrey", 7372944); put("snow", 16775930); put("springgreen", 65407);
/*  82 */     put("steelblue", 4620980); put("tan", 13808780); put("teal", 32896);
/*  83 */     put("thistle", 14204888); put("tomato", 16737095); put("turquoise", 4251856);
/*  84 */     put("violet", 15631086); put("wheat", 16113331); put("white", 16777215);
/*  85 */     put("whitesmoke", 16119285); put("yellow", 16776960); put("yellowgreen", 10145074);
/*  86 */     put("aqua", 5636095); put("dark_aqua", 43690); put("dark_blue", 170);
/*  87 */     put("dark_gray", 5592405); put("dark_green", 43520); put("dark_purple", 11141290);
/*  88 */     put("dark_red", 11141120); put("gold", 16755200); put("light_purple", 16733695);
/*  89 */     put("red", 16733525); put("yellow", 16777045); put("white", 16777215);
/*     */   }
/*     */   
/*     */   private static void put(String name, int rgb) {
/*  93 */     NAMES.put(name, Integer.valueOf(rgb));
/*     */   }
/*     */   
/*     */   public static String toLegacy(String raw) {
/*  97 */     if (raw == null || raw.isEmpty()) {
/*  98 */       return "";
/*     */     }
/* 100 */     StringBuilder sb = new StringBuilder(raw.length() + 16);
/* 101 */     Matcher m = TOKEN.matcher(raw);
/* 102 */     int last = 0;
/* 103 */     while (m.find()) {
/* 104 */       String full = m.group();
/* 105 */       sb.append(raw, last, m.start());
/* 106 */       int rgb = tokenRgb(full);
/* 107 */       if (rgb >= 0) {
/* 108 */         sb.append(hexLegacy(rgb));
/*     */       } else {
/* 110 */         sb.append(full);
/*     */       } 
/* 112 */       last = m.end();
/*     */     } 
/* 114 */     sb.append(raw, last, raw.length());
/* 115 */     return sb.toString();
/*     */   }
/*     */   
/*     */   public static Color bukkit(String raw, Color def) {
/* 119 */     int rgb = parse(raw);
/* 120 */     return (rgb >= 0) ? Color.fromRGB(rgb) : def;
/*     */   }
/*     */   
/*     */   public static BarColor bar(String raw, BarColor def) {
/* 124 */     if (raw == null) {
/* 125 */       return def;
/*     */     }
/* 127 */     String up = raw.trim().toUpperCase(Locale.ROOT);
/* 128 */     if (up.startsWith("#")) {
/* 129 */       up = up.substring(1);
/*     */     }
/* 131 */     for (BarColor c : BarColor.values()) {
/* 132 */       if (c.name().equals(up)) {
/* 133 */         return c;
/*     */       }
/*     */     } 
/* 136 */     int rgb = parse(raw);
/* 137 */     if (rgb < 0) {
/* 138 */       return def;
/*     */     }
/* 140 */     BarColor best = def;
/* 141 */     double bestDist = Double.MAX_VALUE;
/* 142 */     for (BarColor c : BarColor.values()) {
/* 143 */       double d = dist(rgb, ((Integer)BAR_RGB.get(c)).intValue());
/* 144 */       if (d < bestDist) {
/* 145 */         bestDist = d;
/* 146 */         best = c;
/*     */       } 
/*     */     } 
/* 149 */     return best;
/*     */   }
/*     */   
/* 152 */   private static final Map<BarColor, Integer> BAR_RGB = new HashMap<>();
/*     */   
/*     */   static {
/* 155 */     BAR_RGB.put(BarColor.PINK, Integer.valueOf(15961002));
/* 156 */     BAR_RGB.put(BarColor.BLUE, Integer.valueOf(3949738));
/* 157 */     BAR_RGB.put(BarColor.RED, Integer.valueOf(16733525));
/* 158 */     BAR_RGB.put(BarColor.GREEN, Integer.valueOf(5635925));
/* 159 */     BAR_RGB.put(BarColor.YELLOW, Integer.valueOf(16777045));
/* 160 */     BAR_RGB.put(BarColor.PURPLE, Integer.valueOf(11141290));
/* 161 */     BAR_RGB.put(BarColor.WHITE, Integer.valueOf(16777215));
/*     */   }
/*     */   
/*     */   public static int parse(String raw) {
/* 165 */     if (raw == null) {
/* 166 */       return -1;
/*     */     }
/* 168 */     String s = raw.trim();
/* 169 */     if (s.startsWith("<color:#") && s.endsWith(">")) {
/* 170 */       s = s.substring(1, s.length() - 1).substring("color:".length());
/*     */     }
/* 172 */     if (s.length() >= 3) {
/* 173 */       char first = s.charAt(0);
/* 174 */       char last = s.charAt(s.length() - 1);
/* 175 */       if ((first == '{' && last == '}') || (first == '[' && last == ']') || (first == '<' && last == '>')) {
/* 176 */         s = s.substring(1, s.length() - 1).trim();
/* 177 */         int gt = s.indexOf('>');
/* 178 */         if (gt >= 0) {
/* 179 */           s = s.substring(0, gt).trim();
/*     */         }
/*     */       } 
/*     */     } 
/* 183 */     if (s.startsWith("#")) {
/* 184 */       s = s.substring(1).trim();
/*     */     }
/* 186 */     if (s.length() == 6 && s.matches("[0-9A-Fa-f]{6}")) {
/* 187 */       return Integer.parseInt(s, 16);
/*     */     }
/* 189 */     int rgb = named(s);
/* 190 */     if (rgb >= 0) {
/* 191 */       return rgb;
/*     */     }
/* 193 */     return shade(s);
/*     */   }
/*     */   
/*     */   private static int tokenRgb(String token) {
/* 197 */     String s = token;
/* 198 */     if (s.startsWith("<color:#")) {
/* 199 */       s = s.substring(7, s.length() - 1);
/* 200 */       return hex6(s);
/*     */     } 
/* 202 */     if (s.startsWith("{") && s.endsWith("}")) {
/* 203 */       String inner = s.substring(1, s.length() - 1);
/* 204 */       int gt = inner.indexOf('>');
/* 205 */       if (gt >= 0) {
/* 206 */         inner = inner.substring(0, gt);
/*     */       }
/* 208 */       inner = inner.trim();
/* 209 */       return hexOrName(inner);
/*     */     } 
/* 211 */     if ((s.startsWith("[") && s.endsWith("]")) || (s.startsWith("<") && s.endsWith(">"))) {
/* 212 */       String inner = s.substring(1, s.length() - 1).trim();
/* 213 */       return hexOrName(inner);
/*     */     } 
/* 215 */     if (s.startsWith("&#")) {
/* 216 */       return hex6(s.substring(2));
/*     */     }
/* 218 */     if (s.startsWith("#")) {
/* 219 */       String name = s.substring(1).trim();
/* 220 */       int rgb = named(name);
/* 221 */       if (rgb >= 0) {
/* 222 */         return rgb;
/*     */       }
/* 224 */       return shade(name);
/*     */     } 
/* 226 */     return -1;
/*     */   }
/*     */   
/*     */   private static int hexOrName(String s) {
/* 230 */     if (s.startsWith("#")) {
/* 231 */       s = s.substring(1);
/*     */     }
/* 233 */     if (s.length() == 6 && s.matches("[0-9A-Fa-f]{6}")) {
/* 234 */       return Integer.parseInt(s, 16);
/*     */     }
/* 236 */     int rgb = named(s);
/* 237 */     if (rgb >= 0) {
/* 238 */       return rgb;
/*     */     }
/* 240 */     return shade(s);
/*     */   }
/*     */   
/*     */   private static int hex6(String s) {
/* 244 */     if (s.length() == 6 && s.matches("[0-9A-Fa-f]{6}")) {
/* 245 */       return Integer.parseInt(s, 16);
/*     */     }
/* 247 */     return -1;
/*     */   }
/*     */   
/*     */   private static int named(String lower) {
/* 251 */     lower = lower.toLowerCase(Locale.ROOT);
/* 252 */     if (lower.contains(" ")) {
/* 253 */       lower = lower.replace(" ", "_");
/*     */     }
/* 255 */     Integer v = NAMES.get(lower);
/* 256 */     return (v == null) ? -1 : v.intValue();
/*     */   }
/*     */   
/*     */   private static int shade(String lower) {
/* 260 */     for (String prefix : new String[] { "light", "dark", "medium", "pale" }) {
/* 261 */       if (lower.startsWith(prefix) && lower.length() > prefix.length()) {
/* 262 */         int base = named(lower.substring(prefix.length()));
/* 263 */         if (base >= 0) {
/* 264 */           switch (prefix) {
/*     */             case "light":
/* 266 */               return blend(base, 16777215, 0.45F);
/*     */             case "dark":
/* 268 */               return scale(base, 0.55F);
/*     */             case "medium":
/* 270 */               return base;
/*     */           } 
/* 272 */           return blend(base, 16777215, 0.55F);
/*     */         } 
/*     */       } 
/*     */     } 
/*     */     
/* 277 */     return -1;
/*     */   }
/*     */   
/*     */   private static int scale(int rgb, float f) {
/* 281 */     int r = (int)Math.min(255.0F, (rgb >> 16 & 0xFF) * f);
/* 282 */     int g = (int)Math.min(255.0F, (rgb >> 8 & 0xFF) * f);
/* 283 */     int b = (int)Math.min(255.0F, (rgb & 0xFF) * f);
/* 284 */     return r << 16 | g << 8 | b;
/*     */   }
/*     */   
/*     */   private static int blend(int rgb, int other, float t) {
/* 288 */     int r = Math.round((rgb >> 16 & 0xFF) * (1.0F - t) + (other >> 16 & 0xFF) * t);
/* 289 */     int g = Math.round((rgb >> 8 & 0xFF) * (1.0F - t) + (other >> 8 & 0xFF) * t);
/* 290 */     int b = Math.round((rgb & 0xFF) * (1.0F - t) + (other & 0xFF) * t);
/* 291 */     return Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
/*     */   }
/*     */   
/*     */   private static double dist(int rgb, int other) {
/* 295 */     double dr = ((rgb >> 16 & 0xFF) - (other >> 16 & 0xFF));
/* 296 */     double dg = ((rgb >> 8 & 0xFF) - (other >> 8 & 0xFF));
/* 297 */     double db = ((rgb & 0xFF) - (other & 0xFF));
/* 298 */     return dr * dr + dg * dg + db * db;
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private static String hexLegacy(int rgb) {
/* 305 */     char[] hex = { 'x', hexChar(rgb >> 20 & 0xF), hexChar(rgb >> 16 & 0xF), hexChar(rgb >> 12 & 0xF), hexChar(rgb >> 8 & 0xF), hexChar(rgb >> 4 & 0xF), hexChar(rgb & 0xF) };
/* 306 */     StringBuilder sb = new StringBuilder(13);
/* 307 */     for (char c : hex) {
/* 308 */       sb.append('&').append(c);
/*     */     }
/* 310 */     return sb.toString();
/*     */   }
/*     */   
/*     */   private static char hexChar(int v) {
/* 314 */     return (v < 10) ? (char)(48 + v) : (char)(65 + v - 10);
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\Colors.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */