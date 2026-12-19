/*     */ package dev.qqshield.util;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import java.io.File;
/*     */ import java.io.IOException;
/*     */ import java.io.InputStream;
/*     */ import java.io.InputStreamReader;
/*     */ import java.nio.charset.StandardCharsets;
/*     */ import java.nio.file.CopyOption;
/*     */ import java.nio.file.Files;
/*     */ import java.nio.file.StandardCopyOption;
/*     */ import java.util.ArrayList;
/*     */ import java.util.HashMap;
/*     */ import java.util.HashSet;
/*     */ import java.util.List;
/*     */ import java.util.Map;
/*     */ import java.util.Set;
/*     */ import java.util.regex.Matcher;
/*     */ import java.util.regex.Pattern;
/*     */ import org.bukkit.configuration.file.FileConfiguration;
/*     */ import org.bukkit.configuration.file.YamlConfiguration;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public final class Yml
/*     */ {
/*     */   public static final String VERSION_KEY = "config-version";
/*     */   
/*     */   public static YamlConfiguration jar(QQShield plugin, String path) {
/*     */     
/*  35 */     try { InputStream in = plugin.getResource(path); 
/*  36 */       try { if (in == null)
/*  37 */         { YamlConfiguration yamlConfiguration1 = null;
/*     */ 
/*     */           
/*  40 */           if (in != null) in.close();  return yamlConfiguration1; }  YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)); if (in != null) in.close();  return yamlConfiguration; } catch (Throwable throwable) { if (in != null) try { in.close(); } catch (Throwable throwable1) { throwable.addSuppressed(throwable1); }   throw throwable; }  } catch (Throwable t)
/*  41 */     { plugin.getLogger().warning("Не удалось прочитать ресурс " + path + ": " + t.getMessage());
/*  42 */       return null; }
/*     */   
/*     */   }
/*     */   
/*     */   public static int version(FileConfiguration cfg) {
/*  47 */     if (cfg == null || !cfg.contains("config-version")) {
/*  48 */       return 0;
/*     */     }
/*  50 */     Object v = cfg.get("config-version");
/*  51 */     if (v instanceof Number) { Number n = (Number)v;
/*  52 */       return n.intValue(); }
/*     */     
/*     */     try {
/*  55 */       return Integer.parseInt(String.valueOf(v).trim());
/*  56 */     } catch (NumberFormatException e) {
/*  57 */       return 0;
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public static void upgrade(QQShield plugin, String resource, File file) {
/*     */     int dv;
/*  66 */     if (!file.exists()) {
/*  67 */       plugin.saveResource(resource, false);
/*     */       return;
/*     */     } 
/*  70 */     YamlConfiguration jar = jar(plugin, resource);
/*  71 */     if (jar == null) {
/*     */       return;
/*     */     }
/*  74 */     int jv = version((FileConfiguration)jar);
/*     */     
/*     */     try {
/*  77 */       dv = version((FileConfiguration)YamlConfiguration.loadConfiguration(file));
/*  78 */     } catch (Exception e) {
/*  79 */       plugin.getLogger().warning("Повреждённый " + resource + " на диске — будет восстановлен из jar: " + e
/*  80 */           .getMessage());
/*  81 */       dv = 0;
/*     */     } 
/*  83 */     if (jv <= dv) {
/*     */       return;
/*     */     }
/*     */     try {
/*  87 */       File bak = new File(file.getParentFile(), file.getName() + ".old");
/*  88 */       Files.copy(file.toPath(), bak.toPath(), new CopyOption[] { StandardCopyOption.REPLACE_EXISTING });
/*  89 */     } catch (IOException e) {
/*  90 */       plugin.getLogger().warning("Не удалось создать бэкап " + file.getName() + ": " + e.getMessage());
/*     */     } 
/*     */     try {
/*  93 */       plugin.saveResource(resource, true);
/*  94 */       plugin.getLogger().info("Конфиг " + resource + " обновлён с версии " + dv + " до " + jv + " (старая копия: " + file
/*  95 */           .getName() + ".old)");
/*  96 */     } catch (Throwable t) {
/*  97 */       plugin.getLogger().warning("Не удалось обновить " + resource + ": " + t.getMessage());
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   public static void mergeDefaults(FileConfiguration cfg, YamlConfiguration defs) {
/* 103 */     if (cfg == null || defs == null) {
/*     */       return;
/*     */     }
/* 106 */     for (String key : defs.getKeys(true)) {
/* 107 */       if (!cfg.contains(key, true)) {
/* 108 */         cfg.set(key, defs.get(key));
/*     */       }
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/* 116 */   private static final Pattern KEY_LINE = Pattern.compile("^(\\s*)([A-Za-z0-9_.\\-]+)\\s*:.*$");
/*     */   
/*     */   public static void savePreserving(File file, FileConfiguration cfg) throws IOException {
/* 119 */     String nv = cfg.saveToString();
/* 120 */     if (!file.exists()) {
/* 121 */       Files.write(file.toPath(), nv.getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/*     */       return;
/*     */     } 
/* 124 */     String old = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
/* 125 */     Files.write(file.toPath(), preserveComments(old, nv).getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/*     */   }
/*     */   
/*     */   private static boolean parseKeyLine(String line, List<String> keys, List<Integer> inds) {
/* 129 */     Matcher m = KEY_LINE.matcher(line);
/* 130 */     if (!m.matches()) {
/* 131 */       return false;
/*     */     }
/* 133 */     int indent = m.group(1).length();
/* 134 */     while (!inds.isEmpty() && ((Integer)inds.get(inds.size() - 1)).intValue() >= indent) {
/* 135 */       inds.remove(inds.size() - 1);
/* 136 */       keys.remove(keys.size() - 1);
/*     */     } 
/* 138 */     String key = m.group(2);
/* 139 */     keys.add(key);
/* 140 */     inds.add(Integer.valueOf(indent));
/* 141 */     return true;
/*     */   }
/*     */   
/*     */   private static int inlineIndex(String raw) {
/* 145 */     boolean inS = false, inD = false;
/* 146 */     for (int i = 0; i < raw.length(); i++) {
/* 147 */       char c = raw.charAt(i);
/* 148 */       if (c == '\'' && !inD) {
/* 149 */         inS = !inS;
/* 150 */       } else if (c == '"' && !inS) {
/* 151 */         inD = !inD;
/* 152 */       } else if (c == '#' && !inS && !inD && i > 0 && raw.charAt(i - 1) == ' ') {
/* 153 */         return i - 1;
/*     */       } 
/*     */     } 
/* 156 */     return -1;
/*     */   }
/*     */   
/*     */   private static Map<String, String> collectInline(String old) {
/* 160 */     Map<String, String> out = new HashMap<>();
/* 161 */     List<String> keys = new ArrayList<>();
/* 162 */     List<Integer> inds = new ArrayList<>();
/* 163 */     for (String line : old.split("\n", -1)) {
/* 164 */       String t = line.trim();
/* 165 */       if (!t.startsWith("#") && !t.startsWith("-"))
/*     */       {
/*     */         
/* 168 */         if (parseKeyLine(line, keys, inds)) {
/*     */ 
/*     */           
/* 171 */           int idx = inlineIndex(line);
/* 172 */           if (idx >= 0) {
/* 173 */             String tail = line.substring(idx);
/* 174 */             if (!tail.isEmpty())
/* 175 */               out.putIfAbsent(pathOf(keys), tail); 
/*     */           } 
/*     */         }  } 
/*     */     } 
/* 179 */     return out;
/*     */   }
/*     */   
/*     */   private static String pathOf(List<String> keys) {
/* 183 */     if (keys.isEmpty()) {
/* 184 */       return "";
/*     */     }
/* 186 */     StringBuilder sb = new StringBuilder();
/* 187 */     for (int i = 0; i < keys.size(); i++) {
/* 188 */       if (i > 0) {
/* 189 */         sb.append('.');
/*     */       }
/* 191 */       sb.append(keys.get(i));
/*     */     } 
/* 193 */     return sb.toString();
/*     */   }
/*     */   
/*     */   private static Map<String, List<String>> collectComments(String old) {
/* 197 */     Map<String, List<String>> out = new HashMap<>();
/* 198 */     List<String> keys = new ArrayList<>();
/* 199 */     List<Integer> inds = new ArrayList<>();
/* 200 */     List<String> pending = new ArrayList<>();
/* 201 */     for (String line : old.split("\n", -1)) {
/* 202 */       String t = line.trim();
/* 203 */       if (t.startsWith("#")) {
/* 204 */         pending.add(line);
/*     */       
/*     */       }
/* 207 */       else if (!t.startsWith("-")) {
/*     */ 
/*     */         
/* 210 */         if (parseKeyLine(line, keys, inds))
/*     */         
/*     */         { 
/* 213 */           if (!pending.isEmpty()) {
/* 214 */             String path = pathOf(keys);
/* 215 */             out.putIfAbsent(path, new ArrayList<>());
/* 216 */             ((List<String>)out.get(path)).addAll(pending);
/*     */           } 
/* 218 */           pending.clear(); } 
/*     */       } 
/* 220 */     }  return out;
/*     */   }
/*     */   
/*     */   private static String preserveComments(String old, String nv) {
/* 224 */     Map<String, List<String>> comments = collectComments(old);
/* 225 */     Map<String, String> inline = collectInline(old);
/* 226 */     if (comments.isEmpty() && inline.isEmpty()) {
/* 227 */       return nv;
/*     */     }
/* 229 */     Set<String> placed = new HashSet<>();
/* 230 */     StringBuilder out = new StringBuilder(nv.length() + 512);
/* 231 */     List<String> keys = new ArrayList<>();
/* 232 */     List<Integer> inds = new ArrayList<>();
/* 233 */     for (String line : nv.split("\n")) {
/* 234 */       String t = line.trim();
/* 235 */       if (t.startsWith("-") || !parseKeyLine(line, keys, inds)) {
/* 236 */         out.append(line).append('\n');
/*     */       } else {
/*     */         
/* 239 */         String path = pathOf(keys);
/* 240 */         if (!placed.contains(path)) {
/* 241 */           placed.add(path);
/* 242 */           List<String> cs = comments.get(path);
/* 243 */           if (cs != null) {
/* 244 */             for (String c : cs) {
/* 245 */               out.append(c).append('\n');
/*     */             }
/*     */           }
/*     */         } 
/* 249 */         String tail = inline.get(path);
/* 250 */         if (tail != null && line.indexOf('#') < 0) {
/* 251 */           out.append(line).append(tail).append('\n');
/*     */         } else {
/* 253 */           out.append(line).append('\n');
/*     */         } 
/*     */       } 
/* 256 */     }  return out.toString();
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\Yml.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */