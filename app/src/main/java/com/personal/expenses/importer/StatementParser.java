package com.personal.expenses.importer;

import com.personal.expenses.model.Transaction;
import com.personal.expenses.utils.Categorizer;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative parsers for common CSV exports and text PDFs. Unknown layouts are surfaced for review. */
public final class StatementParser {
    private static final String[] DATE_HEADERS={"date","transaction date","transaction date time","txn date","txn date time","payment date","value date","date time"};
    private static final String[] AMOUNT_HEADERS={"amount","transaction amount","txn amount","amount inr","amount rs","amount rupees","transaction amount inr","transaction amount rs"};
    private static final String[] DEBIT_HEADERS={"debit","debit amount","dr amount","withdrawal","withdrawal amount","withdrawal inr","withdrawal dr","paid out"};
    private static final String[] CREDIT_HEADERS={"credit","credit amount","cr amount","deposit","deposit amount","deposit inr","deposit cr","paid in"};
    private static final String[] TYPE_HEADERS={"type","transaction type","dr cr","cr dr","direction","txn type"};
    private static final String[] STATUS_HEADERS={"status","transaction status","payment status"};
    private static final String[] REFERENCE_HEADERS={"utr","reference","reference id","txn id","transaction id","upi ref","upi transaction id","bank reference number","upi ref no"};
    private static final Pattern PDF_DATE=Pattern.compile("^\\s*(\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}(?:\\s+\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:AM|PM)?)?|\\d{4}-\\d{2}-\\d{2}(?:\\s+\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:AM|PM)?)?|\\d{1,2}[- ](?:JAN|FEB|MAR|APR|MAY|JUN|JUL|AUG|SEP|OCT|NOV|DEC)[, -]+\\d{2,4})\\s+(.*)$",Pattern.CASE_INSENSITIVE);
    private static final Pattern PDF_AMOUNT=Pattern.compile("(?i)(?<![\\w/.-])(?:₹\\s*|rs\\.?\\s*|inr\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?:\\s*(CR|DR|CREDIT|DEBIT))?(?![\\w/.-])");
    private static final Pattern PDF_REF=Pattern.compile("(?i)(?:UTR|REF(?:ERENCE)?|TXN(?:\\s*ID)?)\\s*[:#-]?\\s*([A-Z0-9]{8,})");

    private StatementParser() {}

    public static List<Transaction> parseCsv(String content,String source){
        if("Google Pay".equals(source))return parseGooglePayCsv(content);
        if("PhonePe".equals(source))return parsePhonePeCsv(content);
        if("Paytm".equals(source))return parsePaytmCsv(content);
        if("BHIM".equals(source))return parseBhimCsv(content);
        if("Kotak Bank".equals(source))return parseMappedCsv(content,source,new String[]{"narration","description","particulars","remarks","merchant","transaction details"});
        if("MobiKwik".equals(source))return parseMappedCsv(content,source,new String[]{"merchant","description","transaction details","to from","paid to","counterparty"});
        if("IDFC FIRST Bank".equals(source))return parseMappedCsv(content,source,new String[]{"narration","description","particulars","remarks","merchant","transaction details"});
        return parseBankCsv(content);
    }
    public static List<Transaction> parseGooglePayCsv(String content){return parseMappedCsv(content,"Google Pay",new String[]{"merchant","name","transaction details","upi id","paid to","counterparty"});}
    public static List<Transaction> parsePhonePeCsv(String content){return parseMappedCsv(content,"PhonePe",new String[]{"to from","paid to","paid from","counterparty name","description","remarks"});}
    public static List<Transaction> parsePaytmCsv(String content){return parseMappedCsv(content,"Paytm",new String[]{"merchant name","transaction details","remarks","paid to","description"});}
    public static List<Transaction> parseBhimCsv(String content){return parseMappedCsv(content,"BHIM",new String[]{"payee","payer","beneficiary","transaction details","description"});}
    public static List<Transaction> parseBankCsv(String content){return parseMappedCsv(content,"Generic bank",new String[]{"narration","particulars","description","details","transaction details","remarks","beneficiary name","counterparty"});}

    private static List<Transaction> parseMappedCsv(String content,String source,String[] nameAliases){
        List<List<String>> rows=rows(content);
        int headerAt=-1;
        for(int i=0;i<Math.min(rows.size(),15);i++){
            List<String> candidate=rows.get(i);
            if(find(candidate,DATE_HEADERS)>=0&&(find(candidate,AMOUNT_HEADERS)>=0||find(candidate,DEBIT_HEADERS)>=0||find(candidate,CREDIT_HEADERS)>=0)){headerAt=i;break;}
        }
        if(headerAt<0)throw new IllegalArgumentException("Could not find a header row with date and amount columns. Keep the statement's column headings in the CSV.");
        List<String> h=rows.get(headerAt);
        int date=find(h,DATE_HEADERS),amount=find(h,AMOUNT_HEADERS),debit=find(h,DEBIT_HEADERS),credit=find(h,CREDIT_HEADERS);
        int type=find(h,TYPE_HEADERS),status=find(h,STATUS_HEADERS),name=find(h,nameAliases),ref=find(h,REFERENCE_HEADERS);
        List<Transaction> out=new ArrayList<>();
        for(int i=headerAt+1;i<rows.size();i++){
            List<String> r=rows.get(i);if(r.stream().allMatch(String::isEmpty))continue;
            try{
                String state=get(r,status).toLowerCase(Locale.ROOT);
                if(status>=0&&!state.isEmpty()&&!Arrays.asList("success","successful","succeeded","completed","settled","processed","paid","successfully completed","successfully paid").contains(state))continue;
                long time=parseDate(get(r,date));long paise=0;String dir="";boolean uncertain=false;
                long debitAmount=debit>=0?moneyOrZero(get(r,debit)):0;
                long creditAmount=credit>=0?moneyOrZero(get(r,credit)):0;
                if(debitAmount>0&&creditAmount>0)throw new IllegalArgumentException("Both debit and credit columns contain an amount");
                if(debitAmount>0){paise=debitAmount;dir="DEBIT";}
                else if(creditAmount>0){paise=creditAmount;dir="CREDIT";}
                else {
                    String a=get(r,amount).trim();String upper=a.toUpperCase(Locale.ROOT);
                    if(upper.matches(".*\\b(?:DR|DEBIT)\\b.*"))dir="DEBIT";
                    else if(upper.matches(".*\\b(?:CR|CREDIT)\\b.*"))dir="CREDIT";
                    if(a.startsWith("-")){dir="DEBIT";a=a.substring(1);}
                    else if(a.startsWith("+")){dir="CREDIT";a=a.substring(1);}
                    paise=money(a);
                    if(type>=0)dir=direction(get(r,type),dir);
                    if(dir.isEmpty()){dir="UNKNOWN";uncertain=true;}
                }
                if(type>=0&&"REFUND".equals(direction(get(r,type),"")))dir="REFUND";
                if(paise<=0||time<=0)continue;
                Transaction t=new Transaction();t.amountPaise=paise;t.type=dir;t.counterparty=name<0?"":get(r,name);
                t.category=Categorizer.categoryFor(t.counterparty);t.timestamp=time;t.sourceApp=source;t.sourceType="IMPORT";t.status="SUCCESS";
                t.referenceId=ref<0?"":get(r,ref);t.needsReview=uncertain||t.counterparty.isEmpty()||t.referenceId.isEmpty();out.add(t);
            }catch(Exception e){throw new IllegalArgumentException("Could not reliably parse CSV row "+(i+1)+". Correct its date, amount or direction, then retry.");}
        }
        if(out.isEmpty())throw new IllegalArgumentException("No reliable transaction rows found in this CSV. Check its date, amount and direction columns.");
        return out;
    }

    public static List<Transaction> parseText(String text,String source){
        List<Transaction> out=new ArrayList<>();
        for(String line:text.split("\\r?\\n")){
            Matcher dateMatch=PDF_DATE.matcher(line);if(!dateMatch.matches())continue;
            String date=dateMatch.group(1),details=dateMatch.group(2),upper=details.toUpperCase(Locale.ROOT);
            if(upper.matches(".*\\b(?:FAILED|PENDING|CANCELLED|DECLINED|UNSUCCESSFUL)\\b.*"))continue;
            long when;try{when=parseDate(date);}catch(Exception e){continue;}
            List<Long> amounts=new ArrayList<>();List<String> directions=new ArrayList<>();
            Matcher money=PDF_AMOUNT.matcher(details);
            while(money.find())try{amounts.add(money(money.group(1)));directions.add(money.group(2)==null?"":direction(money.group(2),""));}catch(Exception ignored){}
            if(amounts.isEmpty())continue;
            int selected=-1;String type="";
            for(int i=0;i<directions.size();i++)if(!directions.get(i).isEmpty()){selected=i;type=directions.get(i);break;}
            if(selected<0){if(upper.matches(".*\\b(?:DEBIT|DR|DEBITED|WITHDRAWAL)\\b.*"))type="DEBIT";
                else if(upper.matches(".*\\b(?:CREDIT|CR|CREDITED|DEPOSIT)\\b.*"))type="CREDIT";}
            if(upper.matches(".*\\b(?:REFUND|REVERSED|REVERSAL)\\b.*"))type="REFUND";
            boolean ambiguous=amounts.size()>1;
            if(selected<0)selected=0;
            long value=amounts.get(selected);if(value<=0)continue;
            if(type.isEmpty())type="UNKNOWN";
            Transaction t=new Transaction();t.amountPaise=value;t.type=type;t.timestamp=when;t.sourceApp=source;t.sourceType="IMPORT";t.status="SUCCESS";
            Matcher ref=PDF_REF.matcher(details);t.referenceId=ref.find()?ref.group(1):"";
            String description=details.replace(dateMatch.group(1),"");Matcher strip=PDF_AMOUNT.matcher(description);StringBuilder cleaned=new StringBuilder();int at=0;
            while(strip.find()){cleaned.append(description,at,strip.start()).append(' ');at=strip.end();}cleaned.append(description.substring(at));
            t.counterparty=PDF_REF.matcher(cleaned.toString()).replaceAll(" ").replaceAll("(?i)\\b(?:CREDITED|DEBITED|CREDIT|DEBIT|CR|DR|WITHDRAWAL|DEPOSIT)\\b"," ").replaceAll("\\s+"," ").trim();
            t.category=Categorizer.categoryFor(t.counterparty);t.needsReview=ambiguous||type.equals("UNKNOWN")||t.counterparty.isEmpty()||t.referenceId.isEmpty();out.add(t);
        }
        if(out.isEmpty())throw new IllegalArgumentException("No transaction rows could be read reliably from this PDF. It may be scanned, or its table layout may need manual mapping. Export as CSV or enter rows manually.");
        return out;
    }

    private static List<List<String>> rows(String input){
        String s=input==null?"":input.replace("\uFEFF","");char delimiter=detectDelimiter(s);
        List<List<String>> out=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder cell=new StringBuilder();boolean quoted=false;
        for(int i=0;i<s.length();i++){char ch=s.charAt(i);
            if(ch=='"'){if(quoted&&i+1<s.length()&&s.charAt(i+1)=='"'){cell.append('"');i++;}else quoted=!quoted;}
            else if(!quoted&&(ch==delimiter||ch=='\n'||ch=='\r')){row.add(cell.toString().trim());cell.setLength(0);if(ch!='\t'&&ch!=';'&&ch!='|'&&ch!=','){if(!row.isEmpty())out.add(row);row=new ArrayList<>();if(ch=='\r'&&i+1<s.length()&&s.charAt(i+1)=='\n')i++;}}
            else cell.append(ch);
        }
        row.add(cell.toString().trim());if(!row.isEmpty())out.add(row);return out;
    }
    private static char detectDelimiter(String s){char best=',';int bestScore=-1;String[] lines=s.split("\\r?\\n",20);for(char d:new char[]{',',';','\t','|'}){int score=0;for(String line:lines){if(line.trim().isEmpty())continue;List<String> cells=new ArrayList<>();StringBuilder cell=new StringBuilder();boolean quoted=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='"')quoted=!quoted;else if(c==d&&!quoted){cells.add(cell.toString());cell.setLength(0);}else cell.append(c);}cells.add(cell.toString());if(find(cells,DATE_HEADERS)>=0&&(find(cells,AMOUNT_HEADERS)>=0||find(cells,DEBIT_HEADERS)>=0||find(cells,CREDIT_HEADERS)>=0)){score+=100;break;}score+=Math.min(8,Math.max(0,cells.size()-1));}if(score>bestScore){bestScore=score;best=d;}}return best;}
    private static int find(List<String> headers,String... aliases){for(int i=0;i<headers.size();i++){String current=normalize(headers.get(i));for(String alias:aliases)if(current.equals(normalize(alias)))return i;}return -1;}
    private static String normalize(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim().replaceAll("\\s+"," ");}
    private static String get(List<String> r,int i){return i>=0&&i<r.size()?r.get(i).trim():"";}
    private static long moneyOrZero(String s){return s==null||s.trim().isEmpty()||s.trim().matches("[-–—]+")?0:money(s);}
    private static long money(String s){String cleaned=s.replaceAll("[^0-9.]","");if(cleaned.isEmpty())throw new NumberFormatException("Missing amount");return new BigDecimal(cleaned).movePointRight(2).setScale(0,java.math.RoundingMode.HALF_UP).longValueExact();}
    private static String direction(String value,String fallback){String s=value.toLowerCase(Locale.ROOT).trim();if(s.contains("refund")||s.contains("reversal")||s.contains("reversed"))return "REFUND";if(s.contains("credit")||s.equals("cr")||s.contains("received")||s.contains("deposit"))return "CREDIT";if(s.contains("debit")||s.equals("dr")||s.contains("paid")||s.contains("sent")||s.contains("withdraw"))return "DEBIT";return fallback;}
    private static long parseDate(String value)throws Exception{
        String s=value.trim();String[] formats={"dd/MM/yyyy HH:mm:ss","dd/MM/yyyy HH:mm","dd/MM/yyyy hh:mm:ss a","dd/MM/yyyy hh:mm a","dd/MM/yyyy","d/M/yy","dd-MM-yyyy HH:mm:ss","dd-MM-yyyy HH:mm","dd-MM-yyyy hh:mm:ss a","dd-MM-yyyy hh:mm a","dd-MM-yyyy","d-M-yy","dd.MM.yyyy","yyyy-MM-dd HH:mm:ss","yyyy-MM-dd HH:mm","yyyy-MM-dd hh:mm:ss a","yyyy-MM-dd hh:mm a","yyyy-MM-dd","dd MMM yyyy HH:mm:ss","dd MMM yyyy HH:mm","dd MMM yyyy hh:mm:ss a","dd MMM yyyy hh:mm a","dd MMM yyyy","d MMM yyyy","dd MMM yy","d MMM yy","dd-MMM-yyyy","dd-MMM-yy","d-MMM-yy","dd MMM, yyyy","MM/dd/yyyy"};
        for(String pattern:formats){SimpleDateFormat parser=new SimpleDateFormat(pattern,Locale.US);parser.setLenient(false);try{Date date=parser.parse(s);if(date!=null)return date.getTime();}catch(Exception ignored){}}
        throw new ParseException("date",0);
    }
}
