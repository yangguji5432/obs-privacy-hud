package local.obsprivacy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

final class SpoutNative {
    private SpoutNative() {}
    static final String NAME="OBS Privacy HUD - Minecraft";
    static final String PLATFORM="Windows 64 位（OpenGL）";
    private static final String DLL="obsprivacy-spout-x64.dll";
    private static final String RESOURCE="/natives/windows-x64/"+DLL;
    static boolean platformSupported(String os,String arch) {
        String cpu=arch.toLowerCase(Locale.ROOT);
        return os.toLowerCase(Locale.ROOT).startsWith("windows") && (cpu.equals("amd64") || cpu.equals("x86_64"));
    }
    static synchronized void load() throws IOException {
        if (loaded) return;
        if (!platformSupported(System.getProperty("os.name",""),System.getProperty("os.arch",""))) throw new IOException("Windows x64 only");
        try(var binary=SpoutNative.class.getResourceAsStream(RESOURCE);
            var manifest=SpoutNative.class.getResourceAsStream(RESOURCE+".sha256")) {
            if (binary==null || manifest==null) throw new IOException("Embedded Windows bridge not present");
            byte[] bytes=binary.readAllBytes();
            String expected=new String(manifest.readAllBytes(),java.nio.charset.StandardCharsets.US_ASCII).strip();
            String actual=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if (!actual.equals(expected)) throw new IOException("Embedded Spout bridge checksum mismatch");
            Path dir=Files.createTempDirectory("obsprivacy-spout-");
            Path file=dir.resolve(DLL);
            dir.toFile().deleteOnExit();
            file.toFile().deleteOnExit();
            Files.write(file,bytes,java.nio.file.StandardOpenOption.CREATE_NEW);
            System.load(file.toAbsolutePath().toString());
            if (nAbi()!=1) throw new IOException("Incompatible Spout bridge ABI");
            loaded=true;
        } catch(java.security.NoSuchAlgorithmException ex) { throw new IOException(ex); }
    }
    private static boolean loaded;
    static native int nAbi();
    static native long nOpen(int width,int height);
    static native int nSend(long handle,int texture,int width,int height);
    static native void nClose(long handle);
}
