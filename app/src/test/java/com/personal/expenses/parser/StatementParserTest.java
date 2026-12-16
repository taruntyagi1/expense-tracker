package com.personal.expenses.parser;
import com.personal.expenses.importer.StatementParser;import com.personal.expenses.model.Transaction;import org.junit.Test;import java.util.*;import static org.junit.Assert.*;

public class StatementParserTest {
    @Test public void csvQuotedFieldsAndDebitCredit(){String csv="Date,Amount,Type,Description,UTR\n16/12/2026,120.50,Debit,\"Cafe, Town\",ABC123456789\n17/12/2026,500,Credit,Salary,XYZ123456789\n";List<Transaction> t=StatementParser.parseCsv(csv,"Generic bank");assertEquals(2,t.size());assertEquals("DEBIT",t.get(0).type);assertEquals("Cafe, Town",t.get(0).counterparty);assertEquals(50000,t.get(1).amountPaise);}
    @Test public void rejectsUnmappedHeader(){try{StatementParser.parseCsv("foo,bar\na,b","Generic bank");fail();}catch(IllegalArgumentException expected){}}
    @Test public void bankZeroDebitCreditColumnsAndStatuses(){String csv="Date,Debit,Credit,Status,Narration\n16/12/2026,0.00,1500.00,Success,Salary\n17/12/2026,0.00,100.00,Pending,Pending transfer\n";List<Transaction> tx=StatementParser.parseCsv(csv,"Generic bank");assertEquals(1,tx.size());assertEquals("CREDIT",tx.get(0).type);assertEquals(150000,tx.get(0).amountPaise);}
    @Test public void ambiguousDirectionNeedsReview(){List<Transaction> tx=StatementParser.parseCsv("Date,Amount,Description\n16/12/2026,125.00,Unknown counterparty\n","Generic bank");assertEquals("UNKNOWN",tx.get(0).type);assertTrue(tx.get(0).needsReview);}
}
