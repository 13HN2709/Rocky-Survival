package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Own API key protected locally by Android Keystore AES-GCM; never logged or exported. */
final class PlantRecognitionSettings {
    private static final String ALIAS="rocky_survival_plantnet_api_v1";
    private static final String KEY="keyCiphertext",IV="keyIv";
    private final SharedPreferences prefs;
    PlantRecognitionSettings(Context context){prefs=context.getSharedPreferences("plant_recognition",Context.MODE_PRIVATE);}
    PlantRecognitionMode mode(){return PlantRecognitionMode.fromSaved(prefs.getString("mode",null));}
    boolean select(PlantRecognitionMode mode){return prefs.edit().putString("mode",mode.name()).commit();}
    boolean directUpload(){return prefs.getBoolean("directPhotoUpload",false);}
    boolean setDirectUpload(boolean enabled){return (!enabled||hasKey())&&prefs.edit().putBoolean("directPhotoUpload",enabled).commit();}
    boolean hasKey(){return prefs.contains(KEY)&&prefs.contains(IV);}
    private KeyStore store() throws Exception{KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;}
    private SecretKey secret(boolean create) throws Exception{
        KeyStore k=store();
        if(k.containsAlias(ALIAS)){
            java.security.Key key=k.getKey(ALIAS,null);
            if(key instanceof SecretKey)return (SecretKey)key;
            throw new java.security.GeneralSecurityException("Invalid local key");
        }
        if(!create)throw new java.security.GeneralSecurityException("Key unavailable");
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build());
        return g.generateKey();
    }
    synchronized void saveKey(String key) throws Exception{
        if(!PlantRecognitionMode.validKey(key))throw new IllegalArgumentException("Invalid API key");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,secret(true));
        byte[] plain=key.getBytes(StandardCharsets.UTF_8);
        try{
            byte[] encrypted=c.doFinal(plain);
            if(!prefs.edit().putString(KEY,Base64.encodeToString(encrypted,Base64.NO_WRAP))
                .putString(IV,Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).remove("directPhotoUpload").commit())
                throw new java.io.IOException("Key setting could not be saved");
        }finally{java.util.Arrays.fill(plain,(byte)0);}
    }
    synchronized String readKey() throws Exception{
        if(!hasKey())throw new java.security.GeneralSecurityException("API key not set");
        byte[] iv=Base64.decode(prefs.getString(IV,""),Base64.NO_WRAP);
        byte[] encrypted=Base64.decode(prefs.getString(KEY,""),Base64.NO_WRAP);
        if(iv.length!=12||encrypted.length<17||encrypted.length>272)throw new java.security.GeneralSecurityException("Invalid stored API key");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,secret(false),new GCMParameterSpec(128,iv));
        byte[] plain=c.doFinal(encrypted);
        try{
            String key=new String(plain,StandardCharsets.UTF_8);
            if(!PlantRecognitionMode.validKey(key))throw new java.security.GeneralSecurityException("Invalid API key");
            return key;
        }finally{java.util.Arrays.fill(plain,(byte)0);}
    }
    synchronized void removeKey() throws Exception{
        if(!prefs.edit().remove(KEY).remove(IV).remove("directPhotoUpload").putString("mode",PlantRecognitionMode.OFFLINE_TEACHER.name()).commit())
            throw new java.io.IOException("Could not erase stored key");
        KeyStore k=store();if(k.containsAlias(ALIAS))k.deleteEntry(ALIAS);
    }
}
