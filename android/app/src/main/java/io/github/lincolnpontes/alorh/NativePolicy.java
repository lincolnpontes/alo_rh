package io.github.lincolnpontes.alorh;

import java.net.URI;
import java.net.URLEncoder;
import java.io.UnsupportedEncodingException;

/** Origin and payload rules are independent of Android, so they can be unit tested. */
final class NativePolicy {
    static final String ORIGIN = "https://appassets.androidplatform.net";
    static final int MAX_BYTES = 8 * 1024 * 1024;
    static boolean pdf(byte[] bytes) {
        return bytes!=null&&bytes.length>=8&&bytes.length<=MAX_BYTES
            &&bytes[0]=='%'&&bytes[1]=='P'&&bytes[2]=='D'&&bytes[3]=='F'&&bytes[4]=='-';
    }
    static boolean shareText(String text) { return text!=null&&!text.trim().isEmpty()&&text.length()<=131072; }
    static String whatsappUrl(String phone,String text) {
        if(phone==null||!phone.matches("[1-9][0-9]{7,14}"))throw new IllegalArgumentException("Cadastre um WhatsApp válido para este funcionário.");
        if(!shareText(text)||text.length()>32768)throw new IllegalArgumentException("Resumo vazio ou muito grande para o WhatsApp.");
        try { return "https://wa.me/"+phone+"?text="+URLEncoder.encode(text,"UTF-8").replace("+","%20"); }
        catch(UnsupportedEncodingException impossible){throw new IllegalStateException(impossible);}
    }
    static boolean internal(String url) {
        try {
            URI uri = new URI(url);
            String path = uri.getPath();
            return "https".equals(uri.getScheme()) && "appassets.androidplatform.net".equals(uri.getHost())
                && uri.getUserInfo() == null && uri.getPort() == -1
                && path != null && path.startsWith("/assets/") && !path.contains("..") && !path.contains("\\");
        } catch (Exception ignored) { return false; }
    }
    static boolean external(String url) {
        try { URI uri = new URI(url);
            return "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                && !"appassets.androidplatform.net".equals(uri.getHost());
        } catch (Exception ignored) { return false; }
    }
    static String filename(String name) {
        String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.isEmpty() || safe.equals(".") || safe.equals("..")) safe = "arquivo-alorh";
        return safe.substring(0, Math.min(120, safe.length()));
    }
}
