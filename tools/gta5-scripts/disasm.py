import struct
NAMES={0:'NOP',1:'IADD',2:'ISUB',3:'IMUL',4:'IDIV',5:'IMOD',6:'INOT',7:'INEG',8:'IEQ',9:'INE',10:'IGT',11:'IGE',12:'ILT',13:'ILE',14:'FADD',15:'FSUB',16:'FMUL',17:'FDIV',18:'FMOD',19:'FNEG',20:'FEQ',21:'FNE',22:'FGT',23:'FGE',24:'FLT',25:'FLE',26:'VADD',27:'VSUB',28:'VMUL',29:'VDIV',30:'VNEG',31:'IAND',32:'IOR',33:'IXOR',34:'I2F',35:'F2I',36:'F2V',37:'PUSH_U8',38:'PUSH_U8_U8',39:'PUSH_U8_U8_U8',40:'PUSH_U32',41:'PUSH_F',42:'DUP',43:'DROP',44:'NATIVE',45:'ENTER',46:'LEAVE',47:'LOAD',48:'STORE',49:'STORE_REV',50:'LOAD_N',51:'STORE_N',52:'ARRAY_U8',53:'ARRAY_U8_LOAD',54:'ARRAY_U8_STORE',55:'LOCAL_U8',56:'LOCAL_U8_LOAD',57:'LOCAL_U8_STORE',58:'STATIC_U8',59:'STATIC_U8_LOAD',60:'STATIC_U8_STORE',61:'IADD_U8',62:'IMUL_U8',63:'IOFFSET',64:'IOFFSET_U8',65:'IOFFSET_U8_LOAD',66:'IOFFSET_U8_STORE',67:'PUSH_S16',68:'IADD_S16',69:'IMUL_S16',70:'IOFFSET_S16',71:'IOFFSET_S16_LOAD',72:'IOFFSET_S16_STORE',73:'ARRAY_U16',74:'ARRAY_U16_LOAD',75:'ARRAY_U16_STORE',76:'LOCAL_U16',77:'LOCAL_U16_LOAD',78:'LOCAL_U16_STORE',79:'STATIC_U16',80:'STATIC_U16_LOAD',81:'STATIC_U16_STORE',82:'GLOBAL_U16',83:'GLOBAL_U16_LOAD',84:'GLOBAL_U16_STORE',85:'J',86:'JZ',87:'IEQ_JZ',88:'INE_JZ',89:'IGT_JZ',90:'IGE_JZ',91:'ILT_JZ',92:'ILE_JZ',93:'CALL',94:'GLOBAL_U24',95:'GLOBAL_U24_LOAD',96:'GLOBAL_U24_STORE',97:'PUSH_U24',98:'SWITCH',99:'STRING',100:'STRINGHASH',101:'TEXT_LABEL_ASSIGN_STRING',102:'TEXT_LABEL_ASSIGN_INT',103:'TEXT_LABEL_APPEND_STRING',104:'TEXT_LABEL_APPEND_INT',105:'TEXT_LABEL_COPY',106:'CATCH',107:'THROW',108:'CALLINDIRECT'}
for i,n in enumerate(['PUSH_M1','PUSH_0','PUSH_1','PUSH_2','PUSH_3','PUSH_4','PUSH_5','PUSH_6','PUSH_7','PUSH_FM1','PUSH_F0','PUSH_F1','PUSH_F2','PUSH_F3','PUSH_F4','PUSH_F5','PUSH_F6','PUSH_F7']): NAMES[109+i]=n
def size(op,code,i):
    if op<=36 or op in (42,43) or 47<=op<=51 or op==63 or op in(99,100,105,106,107,108) or 109<=op<=126: return 0
    if op in (37,): return 1
    if op==38: return 2
    if op==39: return 3
    if op in (40,41): return 4
    if op==44: return 3
    if op==45: return 4+code[i+4]
    if op==46: return 2
    if 52<=op<=62 and op!=62 and op!=63: return 1
    if op in (61,62): return 1
    if 64<=op<=66: return 1
    if 67<=op<=84: return 2
    if 85<=op<=92: return 2
    if op in (93,94,95,96,97): return 3
    if op==98: return 1+code[i+1]*6
    if 101<=op<=104: return 1
    return None
def disasm(code):
    """Devuelve (lista de (offset, op, operandos bytes), ok, motivo)."""
    out=[]; i=0; n=len(code)
    while i<n:
        op=code[i]
        if op>126 or op not in NAMES: return out,False,f'opcode inválido {op} en {i}'
        sz=size(op,code,i)
        if sz is None or i+1+sz>n: return out,False,f'operando fuera de rango en {i} (op {NAMES[op]})'
        out.append((i,op,code[i+1:i+1+sz])); i+=1+sz
    return out,True,''
