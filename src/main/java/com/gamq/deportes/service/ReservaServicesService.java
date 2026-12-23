package com.gamq.deportes.service;

import com.gamq.deportes.dto.ReservaServicesDto;
import com.gamq.deportes.dto.ReservaServicesFilter;
import com.gamq.deportes.dto.ReservaServicesBookDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ReservaServicesService {
    Page<ReservaServicesDto> findAll(Pageable pageable);
    Page<ReservaServicesDto> findAll(ReservaServicesFilter filter, Pageable pageable);
    List<ReservaServicesDto> findAll(ReservaServicesFilter filter);
    ReservaServicesDto findByUuid(String uuid);
    ReservaServicesDto findByReservaUuid(String reservaUuid);
    ReservaServicesDto create(ReservaServicesDto dto);
    ReservaServicesDto update(String uuid, ReservaServicesDto dto);
    void delete(String uuid);
    void restoreBookEntriesAfterCancellation(String reservaUuid);
    List<ReservaServicesBookDto> findAvailableBookEntries(String campoUuid);
    List<ReservaServicesBookDto> findAllAvailableBookEntries();
    ReservaServicesBookDto createBookEntry(ReservaServicesBookDto dto);
    void deleteBookEntry(String uuid);
}
