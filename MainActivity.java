package com.ranjha.riderdaily;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {
    EditText date, startKm, endKm, petrolPrice;
    TextView result, monthly;
    DB db;
    final double AVERAGE = 45.0, RATE = 8.0;
    int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle b){ super.onCreate(b); db=new DB(this); build(); refresh(); }
    TextView text(String s,int size,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); if(bold)t.setTypeface(null,Typeface.BOLD); t.setTextColor(0xff18332e); t.setPadding(0,dp(7),0,dp(7)); return t; }
    EditText field(String hint){ EditText e=new EditText(this); e.setSingleLine(true); e.setHint(hint); e.setTextSize(16); e.setInputType( android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); return e; }
    void build(){
        ScrollView sc=new ScrollView(this); LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(18),dp(18),dp(18),dp(24)); root.setBackgroundColor(0xfff3f7f6); sc.addView(root);
        TextView title=text("Rider Daily Manager",24,true); title.setTextColor(0xff075e50); root.addView(title);
        root.addView(text("روزانہ سفر اور آمدنی کا حساب",16,false));
        date=new EditText(this); date.setSingleLine(true); date.setHint("تاریخ DD-MM-YYYY"); date.setText(new SimpleDateFormat("dd-MM-yyyy",Locale.US).format(new Date())); root.addView(label("تاریخ")); root.addView(date);
        startKm=field("مثلاً 12500"); endKm=field("مثلاً 12600"); petrolPrice=field("پٹرول فی لیٹر قیمت (روپے)");
        root.addView(label("موٹر سائیکل شروع KM")); root.addView(startKm); root.addView(label("موٹر سائیکل اختتام KM")); root.addView(endKm); root.addView(label("پٹرول فی لیٹر قیمت")); root.addView(petrolPrice);
        root.addView(text("بائیک اوسط: 45 KM/L     ادائیگی: Rs 8 فی KM",14,true));
        Button save=new Button(this); save.setText("ریکارڈ محفوظ کریں"); save.setAllCaps(false); root.addView(save); save.setOnClickListener(v->save());
        result=text("روزانہ حساب یہاں نظر آئے گا",16,true); root.addView(result);
        root.addView(text("ماہانہ خلاصہ",20,true)); monthly=text("",15,false); root.addView(monthly);
        Button history=new Button(this); history.setText("تمام ریکارڈ دیکھیں"); history.setAllCaps(false); root.addView(history); history.setOnClickListener(v->showHistory());
        Button csv=new Button(this); csv.setText("CSV فائل ایکسپورٹ کریں"); csv.setAllCaps(false); root.addView(csv); csv.setOnClickListener(v->exportCsv());
        setContentView(sc);
    }
    TextView label(String s){ TextView t=text(s,14,true); t.setPadding(0,dp(10),0,0); return t; }
    double num(EditText e){ try{return Double.parseDouble(e.getText().toString().trim());}catch(Exception x){return Double.NaN;} }
    void save(){
        String d=date.getText().toString().trim(); double a=num(startKm), z=num(endKm), p=num(petrolPrice);
        if(!d.matches("\\d{2}-\\d{2}-\\d{4}") || !Double.isFinite(a)||!Double.isFinite(z)||!Double.isFinite(p)||z<a||p<=0){ new AlertDialog.Builder(this).setMessage("براہ کرم درست تاریخ، شروع/اختتام KM اور پٹرول قیمت درج کریں۔").setPositiveButton("ٹھیک ہے",null).show(); return; }
        double km=z-a, litres=km/AVERAGE, fuel=litres*p, income=km*RATE, net=income-fuel;
        db.getWritableDatabase().execSQL("INSERT OR REPLACE INTO records(date,start_km,end_km,price,km,litres,fuel,income,net) VALUES(?,?,?,?,?,?,?,?,?)",new Object[]{d,a,z,p,km,litres,fuel,income,net});
        result.setText(String.format(Locale.US,"آج کے KM: %.2f\nپٹرول استعمال: %.2f لیٹر\nپٹرول خرچ: Rs %.2f\nآمدنی: Rs %.2f\nپٹرول نکال کر: Rs %.2f",km,litres,fuel,income,net)); refresh(); Toast.makeText(this,"ریکارڈ محفوظ ہوگیا",Toast.LENGTH_SHORT).show();
    }
    void refresh(){
        String month=new SimpleDateFormat("MM-yyyy",Locale.US).format(new Date()); Cursor c=db.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(km),0),COALESCE(SUM(fuel),0),COALESCE(SUM(income),0),COALESCE(SUM(net),0) FROM records WHERE substr(date,4,7)=?",new String[]{month});
        if(c.moveToFirst()){ monthly.setText(String.format(Locale.US,"اس ماہ کل KM: %.2f\nپٹرول خرچ: Rs %.2f\nکل آمدنی: Rs %.2f\nپٹرول کے بعد بچت: Rs %.2f\nفی KM پٹرول خرچ: Rs %.2f",c.getDouble(0),c.getDouble(1),c.getDouble(2),c.getDouble(3),c.getDouble(0)>0?c.getDouble(1)/c.getDouble(0):0)); } c.close();
    }
    void showHistory(){ Cursor c=db.getReadableDatabase().rawQuery("SELECT date,km,fuel,income,net FROM records ORDER BY rowid DESC",null); StringBuilder s=new StringBuilder(); while(c.moveToNext()) s.append(c.getString(0)).append(" | KM ").append(String.format(Locale.US,"%.1f",c.getDouble(1))).append(" | Fuel Rs ").append(String.format(Locale.US,"%.0f",c.getDouble(2))).append(" | Income Rs ").append(String.format(Locale.US,"%.0f",c.getDouble(3))).append(" | Net Rs ").append(String.format(Locale.US,"%.0f",c.getDouble(4))).append("\n\n"); c.close(); new AlertDialog.Builder(this).setTitle("روزانہ ریکارڈ").setMessage(s.length()==0?"ابھی کوئی ریکارڈ موجود نہیں":s.toString()).setPositiveButton("بند",null).show(); }
    void exportCsv(){ Cursor c=db.getReadableDatabase().rawQuery("SELECT date,start_km,end_km,price,km,litres,fuel,income,net FROM records ORDER BY date",null); StringBuilder s=new StringBuilder("Date,Start KM,End KM,Petrol Price,KM,Litres,Fuel Cost,Income,Net\n"); while(c.moveToNext()){ for(int i=0;i<9;i++){if(i>0)s.append(',');s.append(c.getString(i));}s.append('\n');}c.close(); Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/csv");send.putExtra(Intent.EXTRA_SUBJECT,"Rider Daily Records");send.putExtra(Intent.EXTRA_TEXT,s.toString());startActivity(Intent.createChooser(send,"CSV شیئر کریں یا محفوظ کریں")); }
    static class DB extends SQLiteOpenHelper { DB(Context c){super(c,"rider_records.db",null,1);} public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE records(date TEXT PRIMARY KEY,start_km REAL,end_km REAL,price REAL,km REAL,litres REAL,fuel REAL,income REAL,net REAL)");} public void onUpgrade(SQLiteDatabase d,int a,int b){} }
}
