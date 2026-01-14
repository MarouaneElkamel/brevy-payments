package com.brevy.payments.service.impl;

import com.brevy.payments.domain.Decision;
import com.brevy.payments.repository.DecisionRepository;
import com.brevy.payments.service.DecisionService;
import com.brevy.payments.service.dto.DecisionDTO;
import com.brevy.payments.service.mapper.DecisionMapper;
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
 * Service Implementation for managing {@link com.brevy.payments.domain.Decision}.
 */
@Service
@Transactional
public class DecisionServiceImpl implements DecisionService {

    private static final Logger LOG = LoggerFactory.getLogger(DecisionServiceImpl.class);

    private final DecisionRepository decisionRepository;

    private final DecisionMapper decisionMapper;

    public DecisionServiceImpl(DecisionRepository decisionRepository, DecisionMapper decisionMapper) {
        this.decisionRepository = decisionRepository;
        this.decisionMapper = decisionMapper;
    }

    @Override
    public DecisionDTO save(DecisionDTO decisionDTO) {
        LOG.debug("Request to save Decision : {}", decisionDTO);
        Decision decision = decisionMapper.toEntity(decisionDTO);
        decision = decisionRepository.save(decision);
        return decisionMapper.toDto(decision);
    }

    @Override
    public DecisionDTO update(DecisionDTO decisionDTO) {
        LOG.debug("Request to update Decision : {}", decisionDTO);
        Decision decision = decisionMapper.toEntity(decisionDTO);
        decision = decisionRepository.save(decision);
        return decisionMapper.toDto(decision);
    }

    @Override
    public Optional<DecisionDTO> partialUpdate(DecisionDTO decisionDTO) {
        LOG.debug("Request to partially update Decision : {}", decisionDTO);

        return decisionRepository
            .findById(decisionDTO.getId())
            .map(existingDecision -> {
                decisionMapper.partialUpdate(existingDecision, decisionDTO);

                return existingDecision;
            })
            .map(decisionRepository::save)
            .map(decisionMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DecisionDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Decisions");
        return decisionRepository.findAll(pageable).map(decisionMapper::toDto);
    }

    /**
     *  Get all the decisions where Issue is {@code null}.
     *  @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<DecisionDTO> findAllWhereIssueIsNull() {
        LOG.debug("Request to get all decisions where Issue is null");
        return StreamSupport.stream(decisionRepository.findAll().spliterator(), false)
            .filter(decision -> decision.getIssue() == null)
            .map(decisionMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DecisionDTO> findOne(Long id) {
        LOG.debug("Request to get Decision : {}", id);
        return decisionRepository.findById(id).map(decisionMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete Decision : {}", id);
        decisionRepository.deleteById(id);
    }
}
