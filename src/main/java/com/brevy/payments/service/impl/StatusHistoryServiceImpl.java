package com.brevy.payments.service.impl;

import com.brevy.payments.domain.StatusHistory;
import com.brevy.payments.repository.StatusHistoryRepository;
import com.brevy.payments.service.StatusHistoryService;
import com.brevy.payments.service.dto.StatusHistoryDTO;
import com.brevy.payments.service.mapper.StatusHistoryMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.brevy.payments.domain.StatusHistory}.
 */
@Service
@Transactional
public class StatusHistoryServiceImpl implements StatusHistoryService {

    private static final Logger LOG = LoggerFactory.getLogger(StatusHistoryServiceImpl.class);

    private final StatusHistoryRepository statusHistoryRepository;

    private final StatusHistoryMapper statusHistoryMapper;

    public StatusHistoryServiceImpl(StatusHistoryRepository statusHistoryRepository, StatusHistoryMapper statusHistoryMapper) {
        this.statusHistoryRepository = statusHistoryRepository;
        this.statusHistoryMapper = statusHistoryMapper;
    }

    @Override
    public StatusHistoryDTO save(StatusHistoryDTO statusHistoryDTO) {
        LOG.debug("Request to save StatusHistory : {}", statusHistoryDTO);
        StatusHistory statusHistory = statusHistoryMapper.toEntity(statusHistoryDTO);
        statusHistory = statusHistoryRepository.save(statusHistory);
        return statusHistoryMapper.toDto(statusHistory);
    }

    @Override
    public StatusHistoryDTO update(StatusHistoryDTO statusHistoryDTO) {
        LOG.debug("Request to update StatusHistory : {}", statusHistoryDTO);
        StatusHistory statusHistory = statusHistoryMapper.toEntity(statusHistoryDTO);
        statusHistory = statusHistoryRepository.save(statusHistory);
        return statusHistoryMapper.toDto(statusHistory);
    }

    @Override
    public Optional<StatusHistoryDTO> partialUpdate(StatusHistoryDTO statusHistoryDTO) {
        LOG.debug("Request to partially update StatusHistory : {}", statusHistoryDTO);

        return statusHistoryRepository
            .findById(statusHistoryDTO.getId())
            .map(existingStatusHistory -> {
                statusHistoryMapper.partialUpdate(existingStatusHistory, statusHistoryDTO);

                return existingStatusHistory;
            })
            .map(statusHistoryRepository::save)
            .map(statusHistoryMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StatusHistoryDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all StatusHistories");
        return statusHistoryRepository.findAll(pageable).map(statusHistoryMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StatusHistoryDTO> findOne(Long id) {
        LOG.debug("Request to get StatusHistory : {}", id);
        return statusHistoryRepository.findById(id).map(statusHistoryMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete StatusHistory : {}", id);
        statusHistoryRepository.deleteById(id);
    }
}
