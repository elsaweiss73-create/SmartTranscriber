package il.morin.keyboard;

import android.content.*;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.*;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;

/** Explicit dictionary rules only, encrypted using an Android Keystore device key. */
final class PersonalStore {
    private static final String KEY_ALIAS="morin_keyboard_dictionary_v1";
    private static PersonalStore instance;
    static synchronized PersonalStore get(Context c){if(instance==null)instance=new PersonalStore(c.getApplicationContext());return instance;}
    final android.content.SharedPreferences prefs;
    private PersonalStore(Context c){prefs=c.getSharedPreferences("morin_keyboard",Context.MODE_PRIVATE);}
    private SecretKey key() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(KEY_ALIAS))return (SecretKey)ks.getKey(KEY_ALIAS,null);
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return gen.generateKey();
    }
    private JSONArray read() throws Exception {
        String data=prefs.getString("dictionary",null);if(data==null)return new JSONArray();
        byte[] all=Base64.decode(data,Base64.NO_WRAP);
        if(all.length<13)throw new IllegalStateException("Invalid dictionary");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Arrays.copyOfRange(all,0,12)));
        return new JSONArray(new String(cipher.doFinal(Arrays.copyOfRange(all,12,all.length)),StandardCharsets.UTF_8));
    }
    private void write(JSONArray data) throws Exception {
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());
        byte[] iv=cipher.getIV(), encrypted=cipher.doFinal(data.toString().getBytes(StandardCharsets.UTF_8));
        if(iv.length!=12)throw new IllegalStateException("Unexpected IV size");
        byte[] all=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,all,0,iv.length);
        System.arraycopy(encrypted,0,all,iv.length,encrypted.length);
        if(!prefs.edit().putString("dictionary",Base64.encodeToString(all,Base64.NO_WRAP)).commit())
            throw new IllegalStateException("Storage failed");
    }
    synchronized List<CorrectionEngine.Rule> rules(String scope) {
        List<CorrectionEngine.Rule> rules=new ArrayList<>();
        try{JSONArray a=read();for(String desired:new String[]{scope,"*"}) {
            for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(desired.equals(r.getString("scope")))
                rules.add(new CorrectionEngine.Rule(r.getString("from"),r.getString("to")));}
        }}catch(Exception ignored){/* unavailable: do not expose or silently overwrite encrypted data */}
        return rules;
    }
    synchronized boolean learn(String scope,String from,String to) {
        from=from.trim();to=to.trim();
        if(from.isEmpty()||to.isEmpty()||from.equals(to)||from.length()>80||to.length()>80)return false;
        try{
            JSONArray old=read(),next=new JSONArray();
            for(int i=0;i<old.length();i++){JSONObject r=old.getJSONObject(i);
                if(!(scope.equals(r.getString("scope"))&&from.equals(r.getString("from"))))next.put(r);
            }
            /* Bound by storage rather than the original 500-rule ceiling. */
            if(next.length()>=10000)return false;
            next.put(new JSONObject().put("scope",scope).put("from",from).put("to",to));write(next);return true;
        }catch(Exception e){return false;}
    }
    synchronized int count(){try{return read().length();}catch(Exception e){return -1;}}
    synchronized boolean clear(){return prefs.edit().remove("dictionary").commit();}
}
