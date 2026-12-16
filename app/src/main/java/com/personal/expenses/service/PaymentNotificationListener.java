package com.personal.expenses.service;

import android.service.notification.*;import android.app.Notification;import android.os.Bundle;import android.os.Parcelable;import android.text.TextUtils;
import com.personal.expenses.data.ExpenseDb;import com.personal.expenses.parser.PaymentParser;import com.personal.expenses.model.Transaction;
import java.util.concurrent.*;

public class PaymentNotificationListener extends NotificationListenerService {
    private static final ExecutorService DB=Executors.newSingleThreadExecutor();
    @Override public void onNotificationPosted(StatusBarNotification sbn){
        capture(sbn);
    }
    @Override public void onListenerConnected(){
        super.onListenerConnected();
        try{StatusBarNotification[] active=getActiveNotifications();if(active!=null)for(StatusBarNotification n:active)capture(n);}catch(Exception ignored){/* Listener access can be revoked while connecting. */}
    }
    private void capture(StatusBarNotification sbn){
        if(sbn==null)return;
        String app=PaymentParser.appName(sbn.getPackageName()); if(app==null)return;
        if(!getSharedPreferences("settings",MODE_PRIVATE).getBoolean("track_"+app,false))return;
        Notification n=sbn.getNotification();if(n==null||n.extras==null)return;
        String content=notificationText(n.extras);
        if(content.isEmpty())return;
        Transaction t=PaymentParser.parse(sbn.getPackageName(),content,"",sbn.getPostTime());if(t==null)return;
        DB.execute(()->{try{ExpenseDb db=new ExpenseDb(getApplicationContext());String remembered=db.rememberedCategory(t.counterparty);if(remembered!=null)t.category=remembered;db.save(t);db.close();}catch(Exception ignored){/* Never log private notification content. */}});
    }
    private String notificationText(Bundle extras){
        StringBuilder text=new StringBuilder();
        String[] keys={Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT,
                Notification.EXTRA_SUB_TEXT,Notification.EXTRA_INFO_TEXT,Notification.EXTRA_SUMMARY_TEXT};
        for(String key:keys)append(text,extras.getCharSequence(key));
        CharSequence[] lines=extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if(lines!=null)for(CharSequence line:lines)append(text,line);
        Parcelable[] messages=extras.getParcelableArray(Notification.EXTRA_MESSAGES);
        if(messages!=null)for(Parcelable item:messages)if(item instanceof Bundle){
            Bundle message=(Bundle)item;append(text,message.getCharSequence("text"));
        }
        return text.toString();
    }
    private void append(StringBuilder out,CharSequence value){
        if(value!=null&&!TextUtils.isEmpty(value)){if(out.length()>0)out.append(' ');out.append(value);}
    }
}
