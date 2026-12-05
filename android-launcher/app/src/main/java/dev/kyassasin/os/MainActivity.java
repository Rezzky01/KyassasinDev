package dev.kyassasin.os;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;
import java.util.*;

public class MainActivity extends Activity {
    LinearLayout root, grid;
    EditText search;
    ArrayList<AppEntry> apps = new ArrayList<>();
    int purple = Color.rgb(183, 100, 255);
    static class AppEntry { String label; String pkg; android.graphics.drawable.Drawable icon; AppEntry(String l,String p,android.graphics.drawable.Drawable i){label=l;pkg=p;icon=i;} }
    public void onCreate(Bundle b){ super.onCreate(b); getWindow().setStatusBarColor(Color.rgb(9,5,17)); getWindow().setNavigationBarColor(Color.rgb(9,5,17)); build(); loadApps(); render(""); }
    GradientDrawable bg(int color,int radius){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d; }
    TextView text(String s,int size,int color){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    void build(){
      ScrollView scroll=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(1); root.setPadding(24,34,24,20); root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(28,10,48),Color.rgb(7,5,14),Color.rgb(13,7,27)})); scroll.addView(root); setContentView(scroll);
      TextView brand=text("K Y A S S A S I N D E V",13,purple); brand.setLetterSpacing(.18f); root.addView(brand);
      TextView clock=text(new java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(new Date()),48,Color.WHITE); clock.setPadding(0,24,0,0); root.addView(clock);
      TextView date=text(new java.text.SimpleDateFormat("EEEE, dd MMMM",java.util.Locale.getDefault()).format(new Date()),14,0xFFB9A9C9); root.addView(date);
      search=new EditText(this); search.setSingleLine(true); search.setHint("Cari aplikasi..."); search.setHintTextColor(0xFFB8A8C8); search.setTextColor(Color.WHITE); search.setPadding(18,4,18,4); search.setBackground(bg(0x332C1645,40)); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,54); sp.topMargin=28; root.addView(search,sp);
      TextView title=text("APLIKASI",12,0xFFDCC5FF); title.setPadding(2,28,0,14); root.addView(title);
      grid=new LinearLayout(this); grid.setOrientation(1); root.addView(grid);
      search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){render(s.toString());} public void afterTextChanged(Editable e){}});
    }
    void loadApps(){
      PackageManager pm=getPackageManager();
      for(ApplicationInfo ai:pm.getInstalledApplications(0)){
        Intent launch=pm.getLaunchIntentForPackage(ai.packageName);
        if(launch!=null && !ai.packageName.equals(getPackageName())) apps.add(new AppEntry(pm.getApplicationLabel(ai).toString(),ai.packageName,pm.getApplicationIcon(ai)));
      }
      Collections.sort(apps,(a,b)->a.label.compareToIgnoreCase(b.label));
    }
    void render(String q){
      grid.removeAllViews(); LinearLayout row=null; int col=0;
      for(AppEntry a:apps){ if(!a.label.toLowerCase().contains(q.toLowerCase()))continue;
        if(col%4==0){row=new LinearLayout(this); row.setGravity(Gravity.TOP); grid.addView(row,new LinearLayout.LayoutParams(-1,-2));}
        LinearLayout item=new LinearLayout(this); item.setOrientation(1); item.setGravity(Gravity.CENTER); item.setPadding(3,12,3,14);
        ImageView icon=new ImageView(this); icon.setImageDrawable(a.icon); LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(58,58); item.addView(icon,ip);
        TextView label=text(a.label,11,Color.WHITE); label.setGravity(Gravity.CENTER); label.setMaxLines(2); label.setPadding(0,7,0,0); item.addView(label,new LinearLayout.LayoutParams(-1,-2));
        item.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage(a.pkg); if(i!=null)startActivity(i);});
        row.addView(item,new LinearLayout.LayoutParams(0,-2,1)); col++;
      }
      if(col==0){TextView empty=text("Tidak ada aplikasi ditemukan",13,0xFFB9A9C9); grid.addView(empty);}
    }
}
