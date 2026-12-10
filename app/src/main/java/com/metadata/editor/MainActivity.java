package com.metadata.editor;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int OPEN_FILE=10, SAVE_FILE=11;
    private byte[] data;
    private final ArrayList<Entry> allEntries = new ArrayList<>();
    private final ArrayList<Entry> shownEntries = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private ListView list;
    private TextView status, tableInfo;
    private EditText search;
    private boolean dirty=false;
    private static final String[] TABLES={
        "String literals","String literal data","Strings / nomes","Events","Properties","Methods",
        "Parameter default values","Field default values","Field/parameter default data","Field marshaled sizes",
        "Parameters","Fields","Generic parameters","Generic parameter constraints","Generic containers",
        "Nested types","Interfaces","VTable methods","Interface offsets","Type definitions","Images","Assemblies",
        "Field references","Referenced assemblies","Attribute info","Attribute types","Unresolved virtual call parameter types",
        "Unresolved virtual call parameter ranges","Windows Runtime type names","Exported type definitions","Tabela adicional / desconhecida"
    };

    @Override public void onCreate(Bundle b){ super.onCreate(b); buildUi(); }
    private int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density); }
    private TextView label(String s,int size){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setPadding(dp(12),dp(7),dp(12),dp(7)); return t; }
    private android.graphics.drawable.GradientDrawable shape(int color,int radius,int strokeColor){
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if(strokeColor!=0)d.setStroke(dp(1),strokeColor);
        return d;
    }
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD);
        return t;
    }
    private LinearLayout panel(){
        LinearLayout p=new LinearLayout(this); p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(16),dp(14),dp(16),dp(14)); p.setBackground(shape(0xffffffff,18,0xffe7edf5));
        return p;
    }
    private Button actionButton(String caption,boolean primary){
        Button b=new Button(this); b.setText(caption); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(primary?0xffffffff:0xff183153);
        b.setBackground(shape(primary?0xff1769e0:0xffeaf1fb,14,primary?0:0xffd8e3f1));
        b.setPadding(dp(8),0,dp(8),0); return b;
    }
    private void buildUi(){
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(14),dp(16),dp(8)); root.setBackgroundColor(0xfff3f6fb);

        LinearLayout header=new LinearLayout(this); header.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow=text("UNITY IL2CPP  •  FERRAMENTA ANDROID",10,0xff527096,true);
        header.addView(eyebrow);
        TextView title=text("Metadata Editor",26,0xff142b49,true); title.setPadding(0,dp(3),0,0);
        header.addView(title);
        TextView subtitle=text("Explore, pesquise e edite textos do global-metadata.dat",13,0xff60738d,false);
        subtitle.setPadding(0,dp(3),0,dp(14)); header.addView(subtitle);
        root.addView(header);

        LinearLayout actions= new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button open=actionButton("＋  Abrir ficheiro",true); open.setOnClickListener(v->openFile());
        Button save=actionButton("Guardar cópia",false); save.setOnClickListener(v->saveFile());
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,dp(48),1); ap.setMargins(0,0,dp(8),0);
        actions.addView(open,ap); actions.addView(save,new LinearLayout.LayoutParams(0,dp(48),1));
        root.addView(actions);

        LinearLayout summary=panel(); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);
        sp.setMargins(0,dp(14),0,dp(10)); root.addView(summary,sp);
        summary.addView(text("ESTADO DO FICHEIRO",10,0xff71839a,true));
        status=text("Nenhum ficheiro aberto",15,0xff263d5b,true);
        status.setPadding(0,dp(6),0,dp(4)); summary.addView(status);
        tableInfo=text("Abra um ficheiro global-metadata.dat para consultar a sua estrutura.",12,0xff6b7d94,false);
        summary.addView(tableInfo);

        LinearLayout searchPanel=panel(); LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,-2);
        qp.setMargins(0,0,0,dp(10)); root.addView(searchPanel,qp);
        searchPanel.addView(text("PESQUISAR CONTEÚDO",10,0xff71839a,true));
        search=new EditText(this); search.setSingleLine(true); search.setTextSize(15);
        search.setHint("Nome, classe, método ou texto...");
        search.setPadding(dp(12),dp(8),dp(12),dp(8));
        search.setBackground(shape(0xfff5f8fc,12,0xffe1e8f1));
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){filter(s.toString());}
            public void afterTextChanged(android.text.Editable e){}
        });
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(48)); ep.setMargins(0,dp(8),0,0);
        searchPanel.addView(search,ep);

        LinearLayout results=panel(); results.setPadding(dp(10),dp(12),dp(10),dp(6));
        results.addView(text("RESULTADOS",10,0xff71839a,true));
        TextView note=text("Toque num texto para abrir a edição. As alterações são aplicadas em memória até guardar a cópia.",11,0xff7b8ba0,false);
        note.setPadding(0,dp(4),0,dp(8)); results.addView(note);
        list=new ListView(this); list.setDivider(new android.graphics.drawable.ColorDrawable(0xffe9eef5));
        list.setDividerHeight(dp(1)); list.setBackgroundColor(0xffffffff);
        adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((p,v,pos,id)->editEntry(shownEntries.get(pos)));
        results.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,0,1); root.addView(results,rp);
        setContentView(root);
    }
    private void openFile(){ Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*"); startActivityForResult(i,OPEN_FILE); }
    private void saveFile(){ if(data==null){toast("Abra primeiro um ficheiro.");return;} Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/octet-stream"); i.putExtra(Intent.EXTRA_TITLE,"global-metadata-edited.dat"); startActivityForResult(i,SAVE_FILE); }
    @Override protected void onActivityResult(int req,int res,Intent d){super.onActivityResult(req,res,d); if(res!=RESULT_OK||d==null)return; Uri u=d.getData(); try{
        if(req==OPEN_FILE){ byte[] b=readAll(getContentResolver().openInputStream(u)); parse(b); dirty=false; status.setText("Ficheiro carregado: "+b.length+" bytes • versão "+u32(b,4)); }
        else if(req==SAVE_FILE){ OutputStream o=getContentResolver().openOutputStream(u,"w"); if(o==null)throw new IOException("Não foi possível criar o ficheiro de saída."); o.write(data); o.flush(); o.close(); dirty=false; toast("Cópia guardada com sucesso."); }
    }catch(Exception e){toast("Erro: "+e.getMessage());}}
    private byte[] readAll(InputStream in)throws Exception{if(in==null)throw new IOException("Não foi possível abrir o ficheiro.");ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] buf=new byte[32768];int n;while((n=in.read(buf))>0){if(o.size()+n>100*1024*1024)throw new Exception("Ficheiro demasiado grande (limite 100 MB).");o.write(buf,0,n);}in.close();return o.toByteArray();}
    private long u32(byte[] b,int p){return ((long)b[p]&255)|(((long)b[p+1]&255)<<8)|(((long)b[p+2]&255)<<16)|(((long)b[p+3]&255)<<24);}
    private void parse(byte[] b)throws Exception{
        if(b.length<16||u32(b,0)!=0xFAB11BAFL)throw new Exception("Assinatura IL2CPP inválida.");
        long ver=u32(b,4); if(ver!=27)throw new Exception("Esta versão alpha suporta Metadata versão 27. Versão encontrada: "+ver);
        long strOff=u32(b,0x18), strSize=u32(b,0x1c);
        if(strOff+strSize>b.length||strOff<8)throw new Exception("Região de strings fora dos limites do ficheiro.");
        data=b; allEntries.clear(); shownEntries.clear();
        int start=(int)strOff,end=(int)(strOff+strSize),p=start;
        while(p<end){int z=p;while(z<end&&b[z]!=0)z++; if(z>p){String s=new String(b,p,z-p,StandardCharsets.UTF_8); if(isUseful(s))allEntries.add(new Entry(p,z-p,s));} p=z+1;}
        filter(search.getText().toString());
        StringBuilder sb=new StringBuilder("Versão ").append(ver).append(" • ");
        int pairs=Math.min(TABLES.length,(b.length-8)/8); for(int n=0;n<pairs;n++){int q=8+n*8;long off=u32(b,q),sz=u32(b,q+4);if(off<=b.length&&sz<=b.length-off&&sz>0){sb.append("\n").append(TABLES[n]).append(": ").append(sz).append(" bytes");}}
        tableInfo.setText("Regiões declaradas no cabeçalho:"+sb.toString());
        status.setText("Carregado • "+allEntries.size()+" textos legíveis encontrados.");
    }
    private boolean isUseful(String s){if(s.length()<2||s.length()>500)return false;for(int i=0;i<s.length();i++){char c=s.charAt(i);if(Character.isISOControl(c)&&c!='\t')return false;}return true;}
    private void filter(String q){shownEntries.clear(); if(data==null){if(adapter!=null)adapter.clear();return;} String needle=q==null?"":q.toLowerCase(Locale.ROOT);for(Entry e:allEntries){if(needle.isEmpty()||e.value.toLowerCase(Locale.ROOT).contains(needle)){shownEntries.add(e);if(shownEntries.size()>=2500)break;}} if(adapter!=null){ArrayList<String> rows=new ArrayList<>();for(Entry e:shownEntries)rows.add(e.value+"\nOffset: 0x"+Integer.toHexString(e.offset)+" • "+e.length+" bytes");adapter.clear();adapter.addAll(rows);adapter.notifyDataSetChanged();}}
    private void editEntry(Entry e){EditText input=new EditText(this);input.setText(e.value);input.setSingleLine(true);new AlertDialog.Builder(this).setTitle("Editar texto").setMessage("Offset 0x"+Integer.toHexString(e.offset)+" • "+e.length+" bytes UTF-8. A substituição deve ocupar exatamente o mesmo número de bytes.").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Aplicar",(di,w)->{String v=input.getText().toString();byte[] enc=v.getBytes(StandardCharsets.UTF_8);if(enc.length!=e.length){toast("Tamanho diferente. Necessário: "+e.length+" bytes; recebido: "+enc.length+".");return;}System.arraycopy(enc,0,data,e.offset,enc.length);e.value=v;dirty=true;filter(search.getText().toString());status.setText("Alteração aplicada em memória. Use Guardar cópia para exportar.");}).show();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private static class Entry{int offset,length;String value;Entry(int o,int l,String v){offset=o;length=l;value=v;}}
    @Override public void onBackPressed(){if(dirty)new AlertDialog.Builder(this).setMessage("Existem alterações ainda não exportadas. Sair mesmo assim?").setNegativeButton("Continuar",null).setPositiveButton("Sair",(d,w)->finish()).show();else super.onBackPressed();}
}
