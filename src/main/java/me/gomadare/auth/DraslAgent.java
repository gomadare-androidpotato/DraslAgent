package me.gomadare.auth;

import net.bytebuddy.agent.builder.AgentBuilder;
import net.bytebuddy.asm.Advice;
import static net.bytebuddy.matcher.ElementMatchers.*;
import java.lang.instrument.Instrumentation;

public class DraslAgent {

    public static void premain(String agentArgs, Instrumentation inst) {
        System.out.println("[gomadare-auth] Initializing Universal Argument Hijacker...");

        new AgentBuilder.Default()
                .with(AgentBuilder.RedefinitionStrategy.RETRANSFORMATION)
                .type(declaresMethod(named("main")
                        .and(isStatic())
                        .and(isPublic())
                        .and(takesArguments(String[].class))))
                .transform((builder, typeDescription, classLoader, module, pd) -> builder
                        .visit(Advice.to(MainArgsAdvice.class).on(named("main")))
                ).installOn(inst);
    }

    public static class MainArgsAdvice {
        @Advice.OnMethodEnter
        public static void enter(@Advice.Argument(value = 0, readOnly = false) String[] args) {
            // 重複実行防止フラグのチェック
            if ("true".equals(System.getProperty("myauth.done"))) return;

            // Minecraftのメインクラスかどうかを引数から判定
            boolean isMinecraftMain = false;
            for (String arg : args) {
                if ("--username".equals(arg)) {
                    isMinecraftMain = true;
                    break;
                }
            }
            if (!isMinecraftMain) return;

            // システムプロパティから設定を取得
            String authUrlStr = System.getProperty("myauth.url.auth");
            String signoutUrlStr = System.getProperty("myauth.url.signout");
            String user = System.getProperty("myauth.user");
            String pass = System.getProperty("myauth.pass");
            String manualToken = System.getProperty("myauth.token");
            String autoSignout = System.getProperty("myauth.autosignout", "true");

            String finalToken = manualToken;
            String finalUuid = System.getProperty("myauth.uuid");
            String finalName = user;

            // トークンが直接指定されておらず、認証用URLとユーザー情報がある場合のみ自動認証を実行
            if (finalToken == null && user != null && pass != null && authUrlStr != null) {
                System.out.println("[gomadare-auth] Token not provided. Attempting automatic authentication...");
                try {
                    // 1. Signout (設定が有効かつURLが指定されている場合)
                    if (!"false".equalsIgnoreCase(autoSignout) && signoutUrlStr != null) {
                        try {
                            java.net.URL sUrl = new java.net.URL(signoutUrlStr);
                            java.net.HttpURLConnection sConn = (java.net.HttpURLConnection) sUrl.openConnection();
                            sConn.setRequestMethod("POST");
                            sConn.setRequestProperty("Content-Type", "application/json");
                            sConn.setDoOutput(true);
                            try (java.io.OutputStream os = sConn.getOutputStream()) {
                                os.write(("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                            }
                            sConn.getResponseCode();
                            System.out.println("[gomadare-auth] Signout request sent to: " + signoutUrlStr);
                        } catch (Exception e) {
                            System.err.println("[gomadare-auth] Signout failed (skipped): " + e.getMessage());
                        }
                    }

                    // 2. Authenticate
                    java.net.URL aUrl = new java.net.URL(authUrlStr);
                    java.net.HttpURLConnection aConn = (java.net.HttpURLConnection) aUrl.openConnection();
                    aConn.setRequestMethod("POST");
                    aConn.setRequestProperty("Content-Type", "application/json");
                    aConn.setDoOutput(true);

                    String body = "{\"agent\":{\"name\":\"Minecraft\",\"version\":1},\"username\":\"" + user + "\",\"password\":\"" + pass + "\",\"requestUser\":false}";
                    try (java.io.OutputStream os = aConn.getOutputStream()) {
                        os.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }

                    if (aConn.getResponseCode() == 200) {
                        StringBuilder sb = new StringBuilder();
                        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(aConn.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line.trim());
                        }
                        String response = sb.toString();

                        // JSONレスポンスのパース (RegEx)
                        java.util.regex.Matcher mToken = java.util.regex.Pattern.compile("\"accessToken\":\"(.*?)\"").matcher(response);
                        if (mToken.find()) finalToken = mToken.group(1);

                        java.util.regex.Matcher mUuid = java.util.regex.Pattern.compile("\"id\":\"(.*?)\"").matcher(response);
                        if (mUuid.find()) finalUuid = mUuid.group(1);

                        java.util.regex.Matcher mName = java.util.regex.Pattern.compile("\"name\":\"(.*?)\"").matcher(response);
                        if (mName.find()) finalName = mName.group(1);

                        System.out.println("[gomadare-auth] Authentication successful.");
                    } else {
                        System.err.println("[gomadare-auth] Authentication failed with HTTP error: " + aConn.getResponseCode());
                    }
                } catch (Exception e) {
                    System.err.println("[gomadare-auth] Authentication error: " + e.getMessage());
                }
            }

            // 取得または指定された情報に基づいて引数を書き換え
            for (int i = 0; i < args.length - 1; i++) {
                if ("--username".equals(args[i]) && finalName != null) args[i + 1] = finalName;
                if ("--uuid".equals(args[i]) && finalUuid != null) args[i + 1] = finalUuid;
                if ("--accessToken".equals(args[i]) && finalToken != null) args[i + 1] = finalToken;
                if ("--userType".equals(args[i])) args[i + 1] = System.getProperty("myauth.userType", "mojang");
            }

            System.out.println("[gomadare-auth] Arguments successfully injected.");

            // 完了フラグを立てて、二重実行を防止する
            System.setProperty("myauth.done", "true");
        }
    }
}