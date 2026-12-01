package br.com.financeiro.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.financeiro.entity.Transaction;
import br.com.financeiro.entity.User;
import br.com.financeiro.entity.Wallet;
import br.com.financeiro.report.CsvReportGenerator;
import br.com.financeiro.report.PdfReportGenerator;
import br.com.financeiro.report.ReportGenerator;
import br.com.financeiro.repository.TransactionRepository;

@Service
public class ReportService {

    public record ReportResult(byte[] content, String contentType, String fileName) {
    }

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private WalletAccessService walletAccessService;

    @Transactional(readOnly = true)
    public ReportResult generate(User user, Long walletId, LocalDate startDate, LocalDate endDate, String format) {
        Wallet wallet = walletAccessService.findWalletWithAccess(user, walletId);

        LocalDate start = startDate != null ? startDate : LocalDate.now().withDayOfMonth(1);
        LocalDate end = endDate != null ? endDate : LocalDate.now();

        Page<Transaction> page = transactionRepository.listWithFilters(
                wallet.getId(), null, null, start, end, Pageable.unpaged());
        List<Transaction> transactions = page.getContent();

        ReportGenerator generator = "pdf".equalsIgnoreCase(format)
                ? new PdfReportGenerator()
                : new CsvReportGenerator();

        byte[] content = generator.generate(wallet, transactions, start, end);
        return new ReportResult(content, generator.contentType(), "extrato." + generator.fileExtension());
    }
}