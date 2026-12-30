package id.my.websecurityinsights.hackbar;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** App-private authenticated records using an Android Keystore AES key. */
final class SecureStore {
    private final SharedPreferences prefs;
    private final String scope,alias;
    private SecretKey key;
    private int errors;
    SecureStore(Context context,String scope){this.scope=scope;alias="wsi.hackbar."+scope+".aes.v1";prefs=context.getSharedPreferences(scope,Context.MODE_PRIVATE);}
    private synchronized SecretKey key()throws Exception{
        if(key!=null)return key;
        KeyStore keys=KeyStore.getInstance("AndroidKeyStore");keys.load(null);
        if(keys.containsAlias(alias)){key=(SecretKey)keys.getKey(alias,null);if(key==null)throw new IllegalStateException("Storage key unavailable");return key;}
        if(!prefs.getAll().isEmpty())throw new IllegalStateException("Storage key missing");
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());
        key=gen.generateKey();return key;
    }
    private String record(String name){return scope+":"+name;}
    String getString(String name,String fallback){
        if(!prefs.contains(name))return fallback;
        try{return LocalCrypto.open(key(),record(name),prefs.getString(name,null));}catch(Exception e){errors++;return fallback;}
    }
    boolean getBoolean(String name,boolean fallback){String value=getString(name,null);return value==null?fallback:"true".equals(value);}
    Map<String,?> getAll(){Map<String,String> values=new LinkedHashMap<>();for(String name:prefs.getAll().keySet()){String value=getString(name,null);if(value!=null)values.put(name,value);}return values;}
    boolean contains(String name){return prefs.contains(name);}
    int errorCount(){return errors;}
    Edit edit(){return new Edit();}
    final class Edit {
        private final SharedPreferences.Editor editor=prefs.edit();
        private boolean failed;
        Edit putString(String name,String value){try{editor.putString(name,LocalCrypto.seal(key(),record(name),value));}catch(Exception e){failed=true;errors++;}return this;}
        Edit putBoolean(String name,boolean value){return putString(name,Boolean.toString(value));}
        Edit remove(String name){editor.remove(name);return this;}
        Edit clear(){editor.clear();return this;}
        boolean commit(){return !failed&&editor.commit();}
    }
}
