package com.personal.expenses.importer;

import com.personal.expenses.model.Transaction;import com.personal.expenses.utils.Categorizer;
import java.math.BigDecimal;import java.text.*;import java.util.*;import java.util.regex.*;

/** Conservative CSV parser. Recognizes common bank and UPI column headings; unknown layouts are rejected. */
public final class StatementParser {
    private StatementParser(){}
    public static List<Transaction> parseCsv(String content,String source){
        if("Google Pay".equals(source))return parseGooglePayCsv(content);
        if("PhonePe".equals(source))return parsePhonePeCsv(content);
        if("Paytm".equals(source))return parsePaytmCsv(content);
        if("BHIM".equals(source))return parseBhimCsv(content);
        if("Kotak Bank".equals(source))return parseMappedCsv(content,source,new String[]{"narration","description","particulars","remarks","merchant"});
        if("MobiKwik".equals(source))return parseMappedCsv(content,source,new String[]{"merchant","description","transaction details","to/from","paid to"});
        if("IDFC FIRST Bank".equals(source))return parseMappedCsv(content,source,new String[]{"narration","description","particulars","remarks","merchant"});
        return parseBankCsv(content);
    }
    public static List<Transaction> parseGooglePayCsv(String content){return parseMappedCsv(content,"Google Pay",new String[]{"merchant","name","transaction details","upi id","paid to"});}
    public static List<Transaction> parsePhonePeCsv(String content){return parseMappedCsv(content,"PhonePe",new String[]{"to/from","paid to","paid from","counterparty name"});}
    public static List<Transaction> parsePaytmCsv(String content){return parseMappedCsv(content,"Paytm",new String[]{"merchant name","transaction details","remarks","paid to"});}
    public static List<Transaction> parseBhimCsv(String content){return parseMappedCsv(content,"BHIM",new String[]{"payee","payer","beneficiary","transaction details"});}
    public static List<Transaction> parseBankCsv(String content){return parseMappedCsv(content,"Generic bank",new String[]{"narration","particulars","description","details"});}
    private static List<Transaction> parseMappedCsv(String content,String source,String[] nameAliases){
        List<List<String>> rows=rows(content);if(rows.size()<2)throw new IllegalArgumentException("The CSV has no transaction rows.");
        List<String> h=rows.get(0);int date=find(h,"date","transaction date","txn date","value date"),amount=find(h,"amount","transaction amount","txn amount"),debit=find(h,"debit","withdrawal","paid out"),credit=find(h,"credit","deposit","paid in"),type=find(h,"type","transaction type","dr/cr","direction"),status=find(h,"status","transaction status","payment status"),name=find(h,nameAliases),ref=find(h,"utr","reference","reference id","txn id","transaction id","upi ref","upi transaction id","bank reference number","upi ref no");
        if(date<0|| (amount<0&&debit<0&&credit<0))throw new IllegalArgumentException("Could not identify date and amount columns. Correct the CSV headings before importing.");
        List<Transaction> out=new ArrayList<>();for(int i=1;i<rows.size();i++){List<String> r=rows.get(i);if(r.stream().allMatch(String::isEmpty))continue;try{String state=get(r,status).toLowerCase(Locale.ROOT);if(status>=0&&!state.isEmpty()&&!Arrays.asList("success","successful","completed","settled","processed").contains(state))continue;String ds=get(r,date);long time=parseDate(ds);long paise=0;String dir="";boolean uncertainDirection=false;
            long debitAmount=debit>=0?moneyOrZero(get(r,debit)):0,creditAmount=credit>=0?moneyOrZero(get(r,credit)):0;if(debitAmount>0&&creditAmount>0)throw new IllegalArgumentException("Both debit and credit have amounts");
            if(debitAmount>0){paise=debitAmount;dir="DEBIT";}else if(creditAmount>0){paise=creditAmount;dir="CREDIT";}else{String a=get(r,amount);if(a.startsWith("-")){dir="DEBIT";a=a.substring(1);}else if(a.startsWith("+")){dir="CREDIT";a=a.substring(1);}paise=money(a);if(type>=0)dir=direction(get(r,type),dir);if(dir.isEmpty()){dir="UNKNOWN";uncertainDirection=true;}}
            if(paise<=0||time<=0)continue;Transaction t=new Transaction();t.amountPaise=paise;t.type=dir;t.counterparty=name<0?"":get(r,name);t.category=Categorizer.categoryFor(t.counterparty);t.timestamp=time;t.sourceApp=source;t.sourceType="IMPORT";t.status="SUCCESS";t.referenceId=ref<0?"":get(r,ref);t.needsReview=uncertainDirection||t.counterparty.isEmpty()||t.referenceId.isEmpty();out.add(t);
        }catch(Exception e){throw new IllegalArgumentException("Could not reliably parse CSV row "+(i+1)+". Correct the date/amount/direction or remove statement footer rows, then retry.");}}
        if(out.isEmpty())throw new IllegalArgumentException("No reliable transaction rows found. Try a CSV with date, amount, direction, and description columns.");return out;
    }
    public static List<Transaction> parseText(String text,String source){
        List<Transaction> out=new ArrayList<>();Pattern row=Pattern.compile("^\\s*(\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}(?:\\s+\\d{1,2}:\\d{2}(?::\\d{2})?)?).*?([0-9,]+\\.\\d{2})\\s*(CR|DR|CREDIT|DEBIT)?\\s*$",Pattern.CASE_INSENSITIVE);Pattern ref=Pattern.compile("(?i)(?:UTR|REF(?:ERENCE)?|TXN(?:\\s*ID)?)\\s*[:#-]?\\s*([A-Z0-9]{8,})");
        for(String line:text.split("\\r?\\n")){Matcher m=row.matcher(line);if(!m.matches())continue;try{long when=parseDate(m.group(1));long amount=money(m.group(2));String direction=m.group(3);String upper=line.toUpperCase(Locale.ROOT);if(upper.contains("FAILED")||upper.contains("PENDING")||upper.contains("CANCELLED"))continue;String type=direction==null?(upper.contains(" CREDIT")?"CREDIT":upper.contains(" DEBIT")?"DEBIT":"UNKNOWN"):direction.toUpperCase(Locale.ROOT);if(type.startsWith("C"))type="CREDIT";else if(type.startsWith("D"))type="DEBIT";Transaction t=new Transaction();t.amountPaise=amount;t.type=type;t.timestamp=when;t.sourceApp=source;t.sourceType="IMPORT";t.status="SUCCESS";Matcher r=ref.matcher(line);t.referenceId=r.find()?r.group(1):"";String desc=line.replace(m.group(1),"").replace(m.group(2),"").replace(m.group(3)==null?"":m.group(3),"").replaceAll("(?i)(UTR|REF(?:ERENCE)?|TXN(?:\\s*ID)?)[ :#-]*[A-Z0-9]{8,}","").trim();t.counterparty=desc;t.category=Categorizer.categoryFor(desc);t.needsReview=type.equals("UNKNOWN")||desc.isEmpty()||t.referenceId.isEmpty();out.add(t);}catch(Exception ignored){}}
        if(out.isEmpty())throw new IllegalArgumentException("No statement rows could be read reliably from this PDF. Export it as CSV or enter the transactions manually.");return out;
    }
    private static List<List<String>> rows(String s){List<List<String>> out=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder cell=new StringBuilder();boolean q=false;for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='"'){if(q&&i+1<s.length()&&s.charAt(i+1)=='"'){cell.append('"');i++;}else q=!q;}else if(!q&&(c==','||c=='\n'||c=='\r')){row.add(cell.toString().trim());cell.setLength(0);if(c!=','){if(!row.isEmpty())out.add(row);row=new ArrayList<>();if(c=='\r'&&i+1<s.length()&&s.charAt(i+1)=='\n')i++;}}else cell.append(c);}row.add(cell.toString().trim());if(!row.isEmpty())out.add(row);return out;}
    private static int find(List<String> h,String... keys){for(int i=0;i<h.size();i++){String x=h.get(i).toLowerCase(Locale.ROOT).replace("_"," ").trim();for(String k:keys)if(x.equals(k))return i;}return -1;}
    private static String get(List<String> r,int i){return i>=0&&i<r.size()?r.get(i).trim():"";}
    private static long moneyOrZero(String s){return s==null||s.trim().isEmpty()||s.trim().equals("-")?0:money(s);}
    private static long money(String s){return new BigDecimal(s.replaceAll("[^0-9.]","")).movePointRight(2).setScale(0,java.math.RoundingMode.HALF_UP).longValueExact();}
    private static String direction(String s,String fallback){String v=s.toLowerCase(Locale.ROOT);if(v.contains("credit")||v.equals("cr")||v.contains("received"))return "CREDIT";if(v.contains("debit")||v.equals("dr")||v.contains("paid"))return "DEBIT";return fallback;}
    private static long parseDate(String s)throws Exception{String[] formats={"dd/MM/yyyy HH:mm:ss","dd/MM/yyyy HH:mm","dd/MM/yyyy","yyyy-MM-dd HH:mm:ss","yyyy-MM-dd HH:mm","yyyy-MM-dd","dd-MM-yyyy HH:mm:ss","dd-MM-yyyy HH:mm","dd-MM-yyyy","MM/dd/yyyy","dd.MM.yyyy"};for(String f:formats){SimpleDateFormat p=new SimpleDateFormat(f,Locale.US);p.setLenient(false);try{return p.parse(s).getTime();}catch(Exception ignored){}}throw new ParseException("date",0);}
}
