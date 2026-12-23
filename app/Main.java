package ua.clearframe.local;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
public class Main extends Activity {
 boolean uk=Locale.getDefault().getLanguage().equals("uk"),busy=false;
 LinearLayout box;TextView status,summary;Button pick,share;ArrayList<Uri> saved=new ArrayList<>();
 int green=0xff086556,ink=0xff123b39;
 String t(String u,String e){return uk?u:e;}
 int d(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
 TextView line(String s,int size,int color,int gap){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,d(gap),0,d(5));v.setLineSpacing(d(3),1);box.addView(v);return v;
 }
 Button action(String label){
  Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(17);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(15);b.setMinHeight(d(62));box.addView(b,lp);return b;
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xfff3f8f6);
  scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  getWindow().getDecorView().setSystemUiVisibility(8208);
  box=new LinearLayout(this);box.setOrientation(1);box.setPadding(d(24),d(18),d(24),d(32));scroll.addView(box);setContentView(scroll);
  line("ClearFrame    /    "+t("ОФЛАЙН","OFFLINE"),14,green,12).setTypeface(Typeface.DEFAULT_BOLD);
  line(t("Очистити фото","Clean photos"),31,ink,21).setTypeface(Typeface.DEFAULT_BOLD);
  line(t("Видаліть геодані, дані камери, XMP та позначки C2PA. Зображення зберігаються без повторного стиснення.","Remove location, camera details, XMP and C2PA credentials. Images are saved without recompression."),16,ink,6);
  line("JPEG   ·   PNG   ·   WebP   /   32 MB",13,green,13);
  pick=action(t("Вибрати й очистити","Select and clean"));
  pick.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp"});startActivityForResult(i,1);});
  status=line(t("Ориґінали залишаться без змін.","Originals stay unchanged."),17,green,20);
  status.setTypeface(Typeface.DEFAULT_BOLD);
  summary=line(t("Копії зберігаються в Pictures/ClearFrame. Для кількох фото затисніть перше й виберіть решту.","Copies go to Pictures/ClearFrame. Long-press the first photo to select several."),15,ink,5);
  share=action(t("Поділитися копіями","Share copies"));share.setVisibility(8);share.setOnClickListener(v->send());
  line(t("Зберігаються колірний профіль і орієнтація JPEG. Перевірте поворот інших форматів. Текст на самому фото залишається видимим.","Color profiles and JPEG orientation are retained. Check rotation for other formats. Text visible in the image remains."),13,0xff506964,24);
  if(state==null&&getIntent().getAction()!=null&&getIntent().getAction().startsWith("android.intent.action.SEND"))receive(getIntent(),true);
 }
 protected void onActivityResult(int r,int c,Intent i){super.onActivityResult(r,c,i);if(r==1&&c==RESULT_OK&&i!=null)receive(i,false);}
 void receive(Intent i,boolean ask){
  LinkedHashSet<Uri> set=new LinkedHashSet<>();ClipData clip=i.getClipData();
  if(clip!=null)for(int j=0;j<clip.getItemCount();j++)set.add(clip.getItemAt(j).getUri());
  if(i.getData()!=null)set.add(i.getData());
  if(Intent.ACTION_SEND.equals(i.getAction()))set.add((Uri)i.getParcelableExtra(Intent.EXTRA_STREAM));
  if(Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())){ArrayList<Uri> many=i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);if(many!=null)set.addAll(many);}
  set.remove(null);if(set.isEmpty()||busy)return;
  if(ask)new AlertDialog.Builder(this).setMessage(t("Створити очищені копії? Файлів — ","Create clean copies? Files — ")+set.size()).setPositiveButton(t("Очистити","Clean"),(v,w)->runBatch(set)).setNegativeButton(android.R.string.cancel,null).show();else runBatch(set);
 }
 void runBatch(Set<Uri> set){
  busy=true;pick.setEnabled(false);share.setVisibility(8);saved.clear();summary.setText("");
  new Thread(()->{
   String last="";int j=0;
   for(Uri u:set){
    if(isDestroyed())return;
    final int ix=++j;runOnUiThread(()->status.setText(ix+" / "+set.size()));
    try{last=clean(u);}catch(Exception ex){last=t("Перевірте формат, розмір і доступ до файлу.","Check file format, size and access.");}
   }
   final String msg=last;
   runOnUiThread(()->{busy=false;pick.setEnabled(true);status.setText(t("Збережено ","Saved ")+saved.size()+" / "+set.size());
    summary.setText((set.size()==1?msg+"\n":"")+(saved.size()>0?"Pictures/ClearFrame":"")+(saved.size()<set.size()?t("\nПропущено файлів — ","\nSkipped files — ")+(set.size()-saved.size()):""));
    if(saved.size()>0)share.setVisibility(0);
   });
  }).start();
 }
 String clean(Uri u)throws IOException{
  if(!"content".equals(u.getScheme()))throw new IOException();
  ContentResolver cr=getContentResolver();byte[] a;
  try(InputStream in=cr.openInputStream(u);ByteArrayOutputStream b=new ByteArrayOutputStream()){
   byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1){if(b.size()+n>32000000)throw new IOException();b.write(buf,0,n);}a=b.toByteArray();
  }
  Clean c=new Clean(a);byte[] out=c.result();
  BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(out,0,out.length,opt);if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException();
  ContentValues cv=new ContentValues();cv.put("_display_name","CF_"+System.currentTimeMillis()+"."+c.ext);cv.put("mime_type",c.mime);cv.put("relative_path","Pictures/ClearFrame");cv.put("is_pending",1);
  Uri dest=cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,cv);if(dest==null)throw new IOException();
  try{try(OutputStream os=cr.openOutputStream(dest)){os.write(out);}cv.clear();cv.put("is_pending",0);if(cr.update(dest,cv,null,null)!=1)throw new IOException();saved.add(dest);}
  catch(Exception x){cr.delete(dest,null,null);throw new IOException(x);}
  return opt.outWidth+" × "+opt.outHeight+"  ·  "+c.ext.toUpperCase(Locale.ROOT)+"\n"+t("Оброблено блоків метаданих — ","Metadata blocks processed — ")+c.removed;
 }
 void send(){
  boolean one=saved.size()==1;Intent i=new Intent(one?Intent.ACTION_SEND:Intent.ACTION_SEND_MULTIPLE).setType("image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  if(one)i.putExtra(Intent.EXTRA_STREAM,saved.get(0));else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM,new ArrayList<>(saved));
  startActivity(Intent.createChooser(i,null));
 }
}
