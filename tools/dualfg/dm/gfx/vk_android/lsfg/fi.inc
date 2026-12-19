// Android Frame Interpolation 0.16, qoqoqi (GPL-3.0).
// Adapter for the normal packed plan in fi016/motion/mplan.py.
#include "fi_spv.h"
typedef struct { int32_t i[16]; float f[16]; } fi_pc;
_Static_assert(sizeof(fi_pc)==128,"FI push constant ABI");
typedef struct { lpass *p; VkDescriptorSet sets[2]; VkExtent2D size; fi_pc pc; } fi_op;
struct fi_data { lpass p[8]; fi_op ops[32]; unsigned n; uint64_t last; int valid; };
enum { FI_LUMA, FI_HALF, FI_PACK, FI_SEARCH, FI_MEDIAN, FI_CUT, FI_SYNTH, FI_KEEP };

static void fi_pipeline(lsfg_chain *c, int idx, const uint32_t *words, size_t bytes) {
    if(c->bad) return;
    lpass *p=&c->fi->p[idx];
    VkDescriptorSetLayoutBinding bs[5];
    for(unsigned i=0;i<5;i++) bs[i]=(VkDescriptorSetLayoutBinding){
        .binding=i,.descriptorType=i==4?VK_DESCRIPTOR_TYPE_STORAGE_IMAGE:VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,
        .descriptorCount=1,.stageFlags=VK_SHADER_STAGE_COMPUTE_BIT};
    VkDescriptorSetLayoutCreateInfo dl={VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO,.bindingCount=5,.pBindings=bs};
    VkResult r=vk.vkCreateDescriptorSetLayout(V.dev,&dl,NULL,&p->dsl);
    VkPushConstantRange pc={VK_SHADER_STAGE_COMPUTE_BIT,0,sizeof(fi_pc)};
    VkPipelineLayoutCreateInfo li={VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO,.setLayoutCount=1,.pSetLayouts=&p->dsl,
        .pushConstantRangeCount=1,.pPushConstantRanges=&pc};
    if(!r) r=vk.vkCreatePipelineLayout(V.dev,&li,NULL,&p->pl);
    VkShaderModule sm=VK_NULL_HANDLE;
    VkShaderModuleCreateInfo mi={VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO,.codeSize=bytes,.pCode=words};
    if(!r) r=vk.vkCreateShaderModule(V.dev,&mi,NULL,&sm);
    VkComputePipelineCreateInfo pi={VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO,
        .stage={VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO,.stage=VK_SHADER_STAGE_COMPUTE_BIT,.module=sm,.pName="main"},.layout=p->pl};
    if(!r) r=vk.vkCreateComputePipelines(V.dev,VK_NULL_HANDLE,1,&pi,NULL,&p->pipe);
    if(sm) vk.vkDestroyShaderModule(V.dev,sm,NULL);
    if(r){ VRED("FI016 pipeline %d failed %d",idx,r); c->bad=1; }
}
static void fi_add(lsfg_chain *c,int k,limg *dst,fi_pc params,limg *a,limg *b,limg *d,limg *e){
    if(c->bad || c->fi->n>=32 || !dst || !a){ c->bad=1; return; }
    fi_op *op=&c->fi->ops[c->fi->n++];
    op->p=&c->fi->p[k]; op->size=dst->ext; op->pc=params;
    limg *in[]={a,b?b:a,d?d:a,e?e:a};
    for(int q=0;q<2;q++){
        op->sets[q]=set_new(c,op->p);
        if(c->bad) return;
        lwriter w;
        w_begin(&w,c,op->sets[q]);
        for(int i=0;i<4;i++){
            limg *im=in[i];
            if(im==c->frames[0]) im=c->frames[1-q];
            else if(im==c->frames[1]) im=c->frames[q];
            w_image(&w,VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,c->samp_edge,im->view);
        }
        w_store(&w,dst); w_end(&w);
    }
}
static void fi_init(lsfg_chain *c,VkExtent2D ext,VkImageView dest){
    c->fi=calloc(1,sizeof *c->fi);
    if(!c->fi || ext.width<32 || ext.height<32){ c->bad=1; return; }
    VkDescriptorPoolSize ps[]={{VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,256},{VK_DESCRIPTOR_TYPE_STORAGE_IMAGE,64}};
    VkDescriptorPoolCreateInfo pi={VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO,.maxSets=64,.poolSizeCount=2,.pPoolSizes=ps};
    if(vk.vkCreateDescriptorPool(V.dev,&pi,NULL,&c->pool)){ c->bad=1; return; }
    c->samp_edge=sampler_new(c,VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE,VK_COMPARE_OP_ALWAYS,0);
#define FI_PIPE(i,n) fi_pipeline(c,i,n,sizeof(n))
    FI_PIPE(FI_LUMA,fi_luma); FI_PIPE(FI_HALF,fi_half); FI_PIPE(FI_PACK,fi_pack);
    FI_PIPE(FI_SEARCH,fi_search4p); FI_PIPE(FI_MEDIAN,fi_median); FI_PIPE(FI_CUT,fi_cut);
    FI_PIPE(FI_SYNTH,fi_synth); FI_PIPE(FI_KEEP,fi_keep);
#undef FI_PIPE
    if(c->bad) return;
    int W=ext.width,H=ext.height,n=W*H>3000000?4:3;
    int aw=(int)__builtin_nearbyint((double)W/n),ah=(int)__builtin_nearbyint((double)H/n);
    VkExtent2D sz[4]={{aw,ah}}, grid[4];
    const int S[]={8,4,4,4};
    limg *L[2][4],*P[2][4];
    for(int k=0;k<2;k++) c->frames[k]=img_new(c,ext,LSFG_FORMAT);
    for(int l=0;l<4;l++){
        if(l){
            int x=sz[l-1].width/2,y=sz[l-1].height/2;
            sz[l]=(VkExtent2D){x<8?8:x,y<8?8:y};
        }
        int w=sz[l].width,h=sz[l].height,s=S[l];
        grid[l]=(VkExtent2D){(w+s-1)/s,(h+s-1)/s};
        for(int k=0;k<2;k++){
            L[k][l]=img_new(c,sz[l],VK_FORMAT_R16_SFLOAT);
            P[k][l]=img_new(c,sz[l],LSFG_FORMAT);
            fi_add(c,l?FI_HALF:FI_LUMA,L[k][l],(fi_pc){.i={w,h,l?0:W,l?0:H}},l?L[k][l-1]:c->frames[k],NULL,NULL,NULL);
            fi_add(c,FI_PACK,P[k][l],(fi_pc){.i={w,h}},L[k][l],NULL,NULL,NULL);
        }
    }
    if(c->bad) return;
    const VkFormat fmt=VK_FORMAT_R16G16B16A16_SFLOAT;
    limg *history=img_new(c,grid[0],fmt),*cur=NULL;
    int gx=grid[0].width,gy=grid[0].height;
    for(int l=3;l>=0;l--){
        int gw=grid[l].width,gh=grid[l].height,s=S[l];
        for(int fine=0;fine<=(l==0);fine++){
            int parent=!fine && cur!=NULL, j=parent?l+1:l;
            float ratio=fine?1.f:.5f;
            fi_pc pc={.i={gw,gh,sz[l].width,sz[l].height,grid[j].width,grid[j].height,cur!=NULL,!fine,4,parent?4:0,2,!fine},
                .f={s,ratio*s/S[j],1/ratio,4,-1,1,fine?0:.004f,fine?0:.006f,fine?.5f:1,1.f/(1<<l),
                    (1<<l)/(8.f*gx),(1<<l)/(8.f*gy),2,.01f,fine?0:15,fine?0:.25f}};
            limg *field=img_new(c,grid[l],fmt);
            fi_add(c,FI_SEARCH,field,pc,P[0][l],P[1][l],cur,fine?NULL:history);
            cur=field;
            if(!fine){
                cur=img_new(c,grid[l],fmt);
                fi_add(c,FI_MEDIAN,cur,(fi_pc){.i={gw,gh}},field,NULL,NULL,NULL);
            }
        }
    }
    limg *cut=img_new(c,(VkExtent2D){1,1},fmt);
    fi_add(c,FI_CUT,cut,(fi_pc){.i={20,12},.f={.05f,.5f}},cur,NULL,NULL,NULL);
    limg out={.view=dest,.ext=ext};
    fi_add(c,FI_SYNTH,&out,(fi_pc){.i={W,H,0,1,1,0},.f={aw/(8.f*gx),ah/(8.f*gy),1.f/aw,1.f/ah,1,1,.06f,.45f,.4f,.001f,0,.1f,0,2,.75f,1}},
        c->frames[0],c->frames[1],cur,cut);
    fi_add(c,FI_KEEP,history,(fi_pc){.i={gx,gy},.f={0,0,8}},cur,NULL,NULL,NULL);
}
static void fi_run(lsfg_chain *c,VkCommandBuffer cb,uint64_t count){
    struct fi_data *f=c->fi;
    barrier(cb,VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,VK_ACCESS_MEMORY_READ_BIT|VK_ACCESS_MEMORY_WRITE_BIT,
        VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT,VK_ACCESS_SHADER_READ_BIT|VK_ACCESS_SHADER_WRITE_BIT);
    for(unsigned i=0;i<f->n;i++){
        fi_op *op=&f->ops[i];
        fi_pc pc=op->pc;
        if(!f->valid || f->last+1!=count) pc.i[11]=0;
        vk.vkCmdPushConstants(cb,op->p->pl,VK_SHADER_STAGE_COMPUTE_BIT,0,sizeof pc,&pc);
        run(cb,op->p,op->sets[count%2],(op->size.width+7)/8,(op->size.height+7)/8);
        cbar(cb);
    }
    f->last=count; f->valid=1;
}
