package com.brevy.payments.service.impl;

import com.brevy.payments.domain.InstallmentPlan;
import com.brevy.payments.repository.InstallmentPlanRepository;
import com.brevy.payments.service.InstallmentPlanService;
import com.brevy.payments.service.dto.InstallmentPlanDTO;
import com.brevy.payments.service.mapper.InstallmentPlanMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.brevy.payments.domain.InstallmentPlan}.
 */
@Service
@Transactional
public class InstallmentPlanServiceImpl implements InstallmentPlanService {

    private static final Logger LOG = LoggerFactory.getLogger(InstallmentPlanServiceImpl.class);

    private final InstallmentPlanRepository installmentPlanRepository;

    private final InstallmentPlanMapper installmentPlanMapper;

    public InstallmentPlanServiceImpl(InstallmentPlanRepository installmentPlanRepository, InstallmentPlanMapper installmentPlanMapper) {
        this.installmentPlanRepository = installmentPlanRepository;
        this.installmentPlanMapper = installmentPlanMapper;
    }

    @Override
    public InstallmentPlanDTO save(InstallmentPlanDTO installmentPlanDTO) {
        LOG.debug("Request to save InstallmentPlan : {}", installmentPlanDTO);
        InstallmentPlan installmentPlan = installmentPlanMapper.toEntity(installmentPlanDTO);
        installmentPlan = installmentPlanRepository.save(installmentPlan);
        return installmentPlanMapper.toDto(installmentPlan);
    }

    @Override
    public InstallmentPlanDTO update(InstallmentPlanDTO installmentPlanDTO) {
        LOG.debug("Request to update InstallmentPlan : {}", installmentPlanDTO);
        InstallmentPlan installmentPlan = installmentPlanMapper.toEntity(installmentPlanDTO);
        installmentPlan = installmentPlanRepository.save(installmentPlan);
        return installmentPlanMapper.toDto(installmentPlan);
    }

    @Override
    public Optional<InstallmentPlanDTO> partialUpdate(InstallmentPlanDTO installmentPlanDTO) {
        LOG.debug("Request to partially update InstallmentPlan : {}", installmentPlanDTO);

        return installmentPlanRepository
            .findById(installmentPlanDTO.getId())
            .map(existingInstallmentPlan -> {
                installmentPlanMapper.partialUpdate(existingInstallmentPlan, installmentPlanDTO);

                return existingInstallmentPlan;
            })
            .map(installmentPlanRepository::save)
            .map(installmentPlanMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InstallmentPlanDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all InstallmentPlans");
        return installmentPlanRepository.findAll(pageable).map(installmentPlanMapper::toDto);
    }

    /**
     *  Get all the installmentPlans where Transaction is {@code null}.
     *  @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<InstallmentPlanDTO> findAllWhereTransactionIsNull() {
        LOG.debug("Request to get all installmentPlans where Transaction is null");
        return StreamSupport.stream(installmentPlanRepository.findAll().spliterator(), false)
            .filter(installmentPlan -> installmentPlan.getTransaction() == null)
            .map(installmentPlanMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InstallmentPlanDTO> findOne(Long id) {
        LOG.debug("Request to get InstallmentPlan : {}", id);
        return installmentPlanRepository.findById(id).map(installmentPlanMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete InstallmentPlan : {}", id);
        installmentPlanRepository.deleteById(id);
    }
}
