package io.github.lincolnpontes.alorh;
import org.junit.Test;
import static org.junit.Assert.*;
public class NativePolicyTest {
    @Test public void packagedOriginOnly(){
        assertTrue(NativePolicy.internal("https://appassets.androidplatform.net/assets/index.html?v=1.4.0"));
        for(String url:new String[]{"http://appassets.androidplatform.net/assets/index.html","https://appassets.androidplatform.net.evil.test/assets/index.html","https://evil@appassets.androidplatform.net/assets/index.html","https://appassets.androidplatform.net:444/assets/index.html","https://appassets.androidplatform.net/assets/%2e%2e/config","file:///assets/index.html","javascript:alert(1)"})assertFalse(url,NativePolicy.internal(url));
    }
    @Test public void externalLinksNeverEnterTheWebview(){
        assertTrue(NativePolicy.external("https://wa.me/5583000000000"));
        for(String url:new String[]{"javascript:alert(1)","intent://evil","http://wa.me/123","file:///etc/passwd","https://user:password@wa.me","https://appassets.androidplatform.net/assets/index.html"})assertFalse(url,NativePolicy.external(url));
    }
    @Test public void filenamesCannotAddressDirectories(){
        assertEquals(".._.._secret.json",NativePolicy.filename("../../secret.json"));
        assertEquals("arquivo-alorh",NativePolicy.filename(".."));
        assertEquals(120,NativePolicy.filename("a".repeat(150)).length());
    }
    @Test public void onlyBoundedPdfExportsCanBeShared(){
        assertTrue(NativePolicy.pdf("%PDF-1.7\nexample".getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
        assertFalse(NativePolicy.pdf(null));assertFalse(NativePolicy.pdf(new byte[7]));
        assertFalse(NativePolicy.pdf("<html>Not a PDF</html>".getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
        byte[] oversized=new byte[NativePolicy.MAX_BYTES+1];System.arraycopy("%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII),0,oversized,0,5);assertFalse(NativePolicy.pdf(oversized));
    }
    @Test public void textSharingRejectsEmptyAndOversizedSummaries(){
        assertTrue(NativePolicy.shareText("Resumo: R$ 2.000,00"));
        assertFalse(NativePolicy.shareText(null));assertFalse(NativePolicy.shareText(" \n "));
        assertFalse(NativePolicy.shareText("x".repeat(131073)));
    }
    @Test public void whatsappLinksPreserveRecipientAndExactUnicodeSummary()throws Exception{
        String text="Olá, João!\nR$ 2.000,00 & bônus + vale #1 🧾";
        java.net.URI uri=new java.net.URI(NativePolicy.whatsappUrl("5583999999999",text));
        assertEquals("https",uri.getScheme());assertEquals("wa.me",uri.getHost());assertEquals("/5583999999999",uri.getPath());
        assertEquals(text,java.net.URLDecoder.decode(uri.getRawQuery().substring(5),"UTF-8"));
        assertFalse(uri.getRawQuery().contains("&"));assertNull(uri.getFragment());
    }
    @Test public void whatsappRejectsPhoneAndQueryInjection(){
        for(String phone:new String[]{null,"","123","08399999999","5583999999999&phone=1","+5583999999999","1".repeat(16)})
            assertThrows(IllegalArgumentException.class,()->NativePolicy.whatsappUrl(phone,"Resumo"));
    }
    @Test public void whatsappRejectsEmptyOrOversizedPayloads(){
        for(String text:new String[]{null,""," \n ","x".repeat(32769)})
            assertThrows(IllegalArgumentException.class,()->NativePolicy.whatsappUrl("5583999999999",text));
    }
}
