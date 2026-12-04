//! JNI adapter only. Olm handshake/ratchets and key erasure are implemented by vodozemac.
use serde_json::{json, Value};
use vodozemac::olm::{Account, AccountPickle, Session, SessionConfig, SessionPickle, OlmMessage};
use vodozemac::Curve25519PublicKey;

fn account(value: &Value) -> Result<Account,String> {
    if value.is_null() { Ok(Account::new()) }
    else { serde_json::from_value::<AccountPickle>(value.clone()).map(Account::from_pickle).map_err(|_|"Invalid account state".into()) }
}

/// Input/output are transient memory. The Android adapter must atomically encrypt state before persistence.
pub fn exchange(input: &str) -> Result<String,String> {
    let request:Value=serde_json::from_str(input).map_err(|_|"Invalid request")?;
    let mut acc=account(&request["account"])?;
    let operation=request["operation"].as_str().ok_or("Operation required")?;
    let mut output=json!({});
    match operation {
        "identity" => {
            output["identity"]=json!(acc.curve25519_key().to_base64());
        }
        "prekeys" => {
            let count=request["count"].as_u64().unwrap_or(20).min(50) as usize;
            acc.generate_one_time_keys(count);
            let keys=acc.one_time_keys().into_iter().map(|(id,key)|(id.to_base64(),json!(key.to_base64()))).collect::<serde_json::Map<_,_>>();
            output["prekeys"]=Value::Object(keys);
        }
        "published" => {acc.mark_keys_as_published();}
        "encrypt" => {
            let mut session=if request["session"].is_null() {
                let identity=Curve25519PublicKey::from_base64(request["identity"].as_str().ok_or("Recipient identity required")?).map_err(|_|"Invalid recipient identity")?;
                let prekey=Curve25519PublicKey::from_base64(request["prekey"].as_str().ok_or("One-time prekey required")?).map_err(|_|"Invalid prekey")?;
                acc.create_outbound_session(SessionConfig::version_1(),identity,prekey).map_err(|_|"Cannot establish session")?
            } else {
                Session::from_pickle(serde_json::from_value::<SessionPickle>(request["session"].clone()).map_err(|_|"Invalid session state")?)
            };
            let plaintext=request["plaintext"].as_str().ok_or("Plaintext required")?;
            if plaintext.len()>16000 {return Err("Message too large".into())}
            let encrypted=session.encrypt(plaintext.as_bytes()).map_err(|_|"Encryption failed")?;
            output["message"]=serde_json::to_value(encrypted).map_err(|_|"Message encoding failed")?;
            output["session_id"]=json!(session.session_id());
            output["session"]=serde_json::to_value(session.pickle()).map_err(|_|"State encoding failed")?;
        }
        "decrypt" => {
            let message:OlmMessage=serde_json::from_value(request["message"].clone()).map_err(|_|"Invalid encrypted message")?;
            if request["session"].is_null() {
                let identity=Curve25519PublicKey::from_base64(request["identity"].as_str().ok_or("Sender identity required")?).map_err(|_|"Invalid sender identity")?;
                let OlmMessage::PreKey(prekey)=message else{return Err("Initial prekey message required".into())};
                let result=acc.create_inbound_session(SessionConfig::version_1(),identity,&prekey).map_err(|_|"Cannot establish authenticated session")?;
                output["plaintext"]=json!(String::from_utf8(result.plaintext).map_err(|_|"Invalid text")?);
                output["session_id"]=json!(result.session.session_id());
                output["session"]=serde_json::to_value(result.session.pickle()).map_err(|_|"State encoding failed")?;
            } else {
                let mut session=Session::from_pickle(serde_json::from_value::<SessionPickle>(request["session"].clone()).map_err(|_|"Invalid session state")?);
                let plaintext=session.decrypt(&message).map_err(|_|"Message authentication failed")?;
                output["plaintext"]=json!(String::from_utf8(plaintext).map_err(|_|"Invalid text")?);
                output["session_id"]=json!(session.session_id());
                output["session"]=serde_json::to_value(session.pickle()).map_err(|_|"State encoding failed")?;
            }
        }
        _ => return Err("Unsupported operation".into()),
    }
    output["account"]=serde_json::to_value(acc.pickle()).map_err(|_|"Account state encoding failed")?;
    Ok(output.to_string())
}

use jni::{JNIEnv,objects::{JClass,JString},sys::jstring};
#[no_mangle]
pub extern "system" fn Java_com_homeapp_crypto_OlmNative_exchange(mut env:JNIEnv,_class:JClass,input:JString)->jstring {
    let result=env.get_string(&input).map(|s|s.to_string_lossy().into_owned());
    let output=match result {Ok(input)=>exchange(&input).unwrap_or_else(|error|json!({"error":error}).to_string()),Err(_)=>json!({"error":"Invalid native input"}).to_string()};
    match env.new_string(output) {Ok(value)=>value.into_raw(),Err(_)=>std::ptr::null_mut()}
}

#[cfg(test)]
mod tests {
    use super::*;
    fn run(value:Value)->Value{serde_json::from_str(&exchange(&value.to_string()).unwrap()).unwrap()}
    #[test]
    fn standard_olm_handshake_ratchets_bidirectionally_and_rejects_replays(){
        let alice=run(json!({"operation":"identity"}));
        let bob=run(json!({"operation":"prekeys","count":1}));
        let prekey=bob["prekeys"].as_object().unwrap().values().next().unwrap();
        let bob_identity=run(json!({"operation":"identity","account":bob["account"]}));
        let sent=run(json!({"operation":"encrypt","account":alice["account"],"identity":bob_identity["identity"],"prekey":prekey,"plaintext":"private first message"}));
        assert!(!sent["message"].to_string().contains("private first message"));
        let received=run(json!({"operation":"decrypt","account":bob["account"],"identity":alice["identity"],"message":sent["message"]}));
        assert_eq!(received["plaintext"],"private first message");
        let reply=run(json!({"operation":"encrypt","account":received["account"],"session":received["session"],"plaintext":"private reply"}));
        let response=run(json!({"operation":"decrypt","account":sent["account"],"session":sent["session"],"message":reply["message"]}));
        assert_eq!(response["plaintext"],"private reply");
        assert!(exchange(&json!({"operation":"decrypt","account":response["account"],"session":response["session"],"message":reply["message"]}).to_string()).is_err());
        assert_ne!(sent["session"],response["session"]);
    }
}
