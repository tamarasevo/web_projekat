package rs.ftn.aplikacija.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Sistem automatski generise ponavljajuce transakcije u zadatom intervalu (2.3). */
@Component
public class PonavljajuceTransakcijeScheduler {

    private static final Logger log = LoggerFactory.getLogger(PonavljajuceTransakcijeScheduler.class);

    private final TransakcijaService transakcijaService;

    public PonavljajuceTransakcijeScheduler(TransakcijaService transakcijaService) {
        this.transakcijaService = transakcijaService;
    }

    @Scheduled(cron = "${app.ponavljajuce.cron}")
    public void generisi() {
        int broj = transakcijaService.generisiDospele(LocalDate.now());
        if (broj > 0) {
            log.info("Automatski generisano {} ponavljajucih transakcija", broj);
        }
    }
}
