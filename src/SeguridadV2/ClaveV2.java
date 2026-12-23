package SeguridadV2;
import java.security.*;import java.util.*;import javax.crypto.SecretKeyFactory;import javax.crypto.spec.PBEKeySpec;
public final class ClaveV2 {
 private static final SecureRandom RANDOM=new SecureRandom();
 private static byte[] derivar(char[] clave,byte[] salt,int iter)throws Exception{PBEKeySpec s=new PBEKeySpec(clave,salt,iter,256);try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(s).getEncoded();}finally{s.clearPassword();}}
 public static String crear(char[] clave)throws Exception{if(clave.length<12)throw new IllegalArgumentException("La contraseña requiere al menos 12 caracteres");byte[] salt=new byte[16];RANDOM.nextBytes(salt);int iter=210000;return "pbkdf2_sha256$"+iter+"$"+Base64.getEncoder().encodeToString(salt)+"$"+Base64.getEncoder().encodeToString(derivar(clave,salt,iter));}
 public static boolean verificar(char[] clave,String hash)throws Exception{if(hash==null)return false;String[] v=hash.split("\\$");if(v.length!=4||!"pbkdf2_sha256".equals(v[0]))return false;int iter=Integer.parseInt(v[1]);if(iter<100000||iter>1000000)return false;return MessageDigest.isEqual(derivar(clave,Base64.getDecoder().decode(v[2]),iter),Base64.getDecoder().decode(v[3]));}
 private ClaveV2(){}
}
