package com.personal.expenses.ui;
import android.content.*;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.widget.*;import android.content.res.ColorStateList;

public final class Ui {
    private Ui(){}
    public static int dp(Context c,float v){return (int)(v*c.getResources().getDisplayMetrics().density+.5f);}
    public static int color(Context c,int id){int mode=c.getSharedPreferences("settings",Context.MODE_PRIVATE).getInt("theme",0);if(mode==1||mode==2){boolean dark=mode==2;if(id==com.personal.expenses.R.color.green)return android.graphics.Color.parseColor(dark?"#74C6A0":"#176B4D");if(id==com.personal.expenses.R.color.green_dark)return android.graphics.Color.parseColor("#0F4D38");if(id==com.personal.expenses.R.color.paper)return android.graphics.Color.parseColor(dark?"#111713":"#F6F7F3");if(id==com.personal.expenses.R.color.surface)return android.graphics.Color.parseColor(dark?"#1C241F":"#FFFFFF");if(id==com.personal.expenses.R.color.ink)return android.graphics.Color.parseColor(dark?"#E7EEE9":"#19231F");if(id==com.personal.expenses.R.color.muted)return android.graphics.Color.parseColor(dark?"#A5B1AA":"#68746E");if(id==com.personal.expenses.R.color.red)return android.graphics.Color.parseColor(dark?"#FF8B82":"#B43C3C");}return c.getResources().getColor(id,c.getTheme());}
    public static TextView text(Context c,String s,int size,boolean bold){TextView v=new TextView(c);v.setText(s);v.setTextSize(size);v.setTextColor(color(c,com.personal.expenses.R.color.ink));if(bold)v.setTypeface(null,Typeface.BOLD);return v;}
    public static GradientDrawable bg(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    public static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    public static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    public static void pad(View v,Context c,int h,int vertical){v.setPadding(dp(c,h),dp(c,vertical),dp(c,h),dp(c,vertical));}
    public static Button button(Context c,String s){Button b=new Button(c);b.setText(s);b.setAllCaps(false);return b;}
}
