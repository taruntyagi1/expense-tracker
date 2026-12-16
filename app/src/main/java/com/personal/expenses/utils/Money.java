package com.personal.expenses.utils;

import java.math.BigInteger;

public final class Money {
    private Money() {}
    public static String format(long paise) {
        BigInteger value=BigInteger.valueOf(paise);
        boolean negative=value.signum()<0;
        BigInteger[] parts=value.abs().divideAndRemainder(BigInteger.valueOf(100));
        String digits=parts[0].toString();
        StringBuilder grouped=new StringBuilder();
        int prefixLength=Math.max(0,digits.length()-3);
        if(prefixLength>0){
            int firstGroup=prefixLength%2==0?2:1;
            grouped.append(digits,0,firstGroup);
            for(int i=firstGroup;i<prefixLength;i+=2)grouped.append(',').append(digits,i,i+2);
            grouped.append(',');
        }
        grouped.append(digits,prefixLength,digits.length());
        return "₹"+(negative?"-":"")+grouped+"."+String.format(java.util.Locale.ROOT,"%02d",parts[1].intValue());
    }
}
