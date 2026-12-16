package com.personal.expenses.service;

import android.service.notification.*;import android.app.Notification;import android.os.Bundle;
import com.personal.expenses.data.ExpenseDb;import com.personal.expenses.parser.PaymentParser;import com.personal.expenses.model.Transaction;
import java.util.concurrent.*;

public class PaymentNotificationListener extends NotificationListenerService {
    private static final ExecutorService DB=Executors.newSingleThreadExecutor();
    @Override public void onNotificationPosted(StatusBarNotification sbn){
        String app=PaymentParser.appName(sbn.getPackageName()); if(app==null)return;
        if(!getSharedPreferences("settings",MODE_PRIVATE).getBoolean("track_"+app,false))return;
        Notification n=sbn.getNotification();if(n==null||n.extras==null)return;Bundle b=n.extras;
        CharSequence title=b.getCharSequence(Notification.EXTRA_TITLE),text=b.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if(text==null)text=b.getCharSequence(Notification.EXTRA_TEXT);
        Transaction t=PaymentParser.parse(sbn.getPackageName(),title==null?"":title.toString(),text==null?"":text.toString(),sbn.getPostTime());if(t==null)return;
        DB.execute(()->{try{ExpenseDb db=new ExpenseDb(getApplicationContext());String remembered=db.rememberedCategory(t.counterparty);if(remembered!=null)t.category=remembered;db.save(t);db.close();}catch(Exception ignored){/* Never log private notification content. */}});
    }
}
