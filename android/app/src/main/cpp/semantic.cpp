#include <jni.h>
#include "llama.h"
#include <atomic>
#include <chrono>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

namespace {
std::atomic<long long> cancelled{0};
std::mutex inference_lock;
std::once_flag backend_once;
struct Run { long long id; std::chrono::steady_clock::time_point deadline; };
bool abort_run(void * p) {
    auto *r=static_cast<Run*>(p);
    return cancelled.load()>=r->id || std::chrono::steady_clock::now()>r->deadline;
}
bool progress(float,void *p) {return !abort_run(p);}
void quiet(ggml_log_level,const char *,void *) {}
std::string bytes(JNIEnv *env,jbyteArray arr) {
    if(!arr)return {};
    jsize n=env->GetArrayLength(arr);
    std::string s(static_cast<size_t>(n),'\0');
    if(n)env->GetByteArrayRegion(arr,0,n,reinterpret_cast<jbyte*>(s.data()));
    return s;
}
jbyteArray result(JNIEnv *env,const std::string &s) {
    if(s.empty())return nullptr;
    jbyteArray out=env->NewByteArray(static_cast<jsize>(s.size()));
    if(out)env->SetByteArrayRegion(out,0,static_cast<jsize>(s.size()),reinterpret_cast<const jbyte*>(s.data()));
    return out;
}
}
extern "C" JNIEXPORT void JNICALL Java_il_morin_keyboard_LocalSemanticService_nativeCancel(JNIEnv*,jclass,jlong id) {
    long long prior=cancelled.load();
    while(prior<id&&!cancelled.compare_exchange_weak(prior,id)){}
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_il_morin_keyboard_LocalSemanticService_nativeCorrect(
    JNIEnv *env,jclass,jbyteArray pathBytes,jbyteArray systemBytes,jbyteArray textBytes,jlong id,jint threads) {
    std::lock_guard<std::mutex> lock(inference_lock);
    Run run{id,std::chrono::steady_clock::now()+std::chrono::seconds(45)};
    if(abort_run(&run))return nullptr;
    try{
        std::call_once(backend_once,[]{llama_log_set(quiet,nullptr);llama_backend_init();});
        const auto path=bytes(env,pathBytes),system=bytes(env,systemBytes),text=bytes(env,textBytes);
        if(path.empty()||text.empty()||text.size()>5000)return nullptr;
        auto mp=llama_model_default_params();mp.n_gpu_layers=0;
        mp.progress_callback=progress;mp.progress_callback_user_data=&run;
        std::unique_ptr<llama_model,decltype(&llama_model_free)> model(llama_model_load_from_file(path.c_str(),mp),llama_model_free);
        if(!model||abort_run(&run)||llama_model_has_encoder(model.get()))return nullptr;
        auto *vocab=llama_model_get_vocab(model.get());
        // The two pinned model families use a ChatML single-turn prompt.
        // Dicta's full Jinja template is not recognized by the legacy C API.
        // Restrict to the catalog filenames and reject embedded control markers.
        const bool dicta=path.find("dictalm-hebrew.gguf")!=std::string::npos;
        const bool qwen=path.find("qwen-light.gguf")!=std::string::npos||path.find("qwen-medium.gguf")!=std::string::npos;
        if((!dicta&&!qwen)||system.find("<|")!=std::string::npos||text.find("<|")!=std::string::npos)return nullptr;
        std::string prompt="<|im_start|>system\n"+system+"<|im_end|>\n<|im_start|>user\n"+text;
        prompt+="<|im_end|>\n<|im_start|>assistant\n";
        // Qwen3's documented non-thinking format; Dicta Instruct does not need it.
        if(qwen)prompt+="<think>\n\n</think>\n\n";
        const int n=static_cast<int>(prompt.size());
        std::vector<llama_token> tokens(1000);
        const int count=llama_tokenize(vocab,prompt.data(),n,tokens.data(),tokens.size(),true,true);
        if(count<=0||count>1000)return nullptr;
        tokens.resize(count);
        auto cp=llama_context_default_params();
        cp.n_ctx=1536;cp.n_batch=1024;cp.n_ubatch=128;
        cp.n_threads=threads;cp.n_threads_batch=threads;cp.no_perf=true;
        cp.abort_callback=abort_run;cp.abort_callback_data=&run;
        std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(model.get(),cp),llama_free);
        if(!ctx||abort_run(&run))return nullptr;
        auto sp=llama_sampler_chain_default_params();sp.no_perf=true;
        std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(llama_sampler_chain_init(sp),llama_sampler_free);
        if(!sampler)return nullptr;
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_greedy());
        std::unique_ptr<llama_batch_ext,decltype(&llama_batch_ext_free)> batch(llama_batch_ext_init(ctx.get()),llama_batch_ext_free);
        if(!batch)return nullptr;
        for(int i=0;i<count;i++){
            int idx=llama_batch_ext_add_token(batch.get(),0,tokens[i]);if(idx<0)return nullptr;llama_pos pos=i;
            llama_batch_ext_set_pos(batch.get(),idx,&pos);
        }
        llama_batch_ext_set_output_logits(batch.get(),count-1,true);
        std::string out;int pos=count;bool ended=false;
        for(int i=0;i<384&&!abort_run(&run)&&pos<1536;i++){
            if(llama_process(ctx.get(),LLAMA_PROCESS_TYPE_DECODE,batch.get()))return nullptr;
            llama_token token=llama_sampler_sample(sampler.get(),ctx.get(),-1);
            if(llama_vocab_is_eog(vocab,token)){ended=true;break;}
            char piece[256];int len=llama_token_to_piece(vocab,token,piece,sizeof(piece),0,false);
            if(len<0||out.size()+len>6000)return nullptr;
            out.append(piece,len);
            llama_batch_ext_clear(batch.get());
            int idx=llama_batch_ext_add_token(batch.get(),0,token);if(idx<0)return nullptr;llama_pos next=pos++;
            llama_batch_ext_set_pos(batch.get(),idx,&next);llama_batch_ext_set_output_logits(batch.get(),idx,true);
        }
        return !ended||abort_run(&run)?nullptr:result(env,out);
    }catch(...){return nullptr;}
}
