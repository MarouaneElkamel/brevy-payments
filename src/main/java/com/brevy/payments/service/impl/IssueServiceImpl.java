package com.brevy.payments.service.impl;

import com.brevy.payments.domain.Issue;
import com.brevy.payments.repository.IssueRepository;
import com.brevy.payments.service.IssueService;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.service.mapper.IssueMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.brevy.payments.domain.Issue}.
 */
@Service
@Transactional
public class IssueServiceImpl implements IssueService {

    private static final Logger LOG = LoggerFactory.getLogger(IssueServiceImpl.class);

    private final IssueRepository issueRepository;

    private final IssueMapper issueMapper;

    public IssueServiceImpl(IssueRepository issueRepository, IssueMapper issueMapper) {
        this.issueRepository = issueRepository;
        this.issueMapper = issueMapper;
    }

    @Override
    public IssueDTO save(IssueDTO issueDTO) {
        LOG.debug("Request to save Issue : {}", issueDTO);
        Issue issue = issueMapper.toEntity(issueDTO);
        issue = issueRepository.save(issue);
        return issueMapper.toDto(issue);
    }

    @Override
    public IssueDTO update(IssueDTO issueDTO) {
        LOG.debug("Request to update Issue : {}", issueDTO);
        Issue issue = issueMapper.toEntity(issueDTO);
        issue = issueRepository.save(issue);
        return issueMapper.toDto(issue);
    }

    @Override
    public Optional<IssueDTO> partialUpdate(IssueDTO issueDTO) {
        LOG.debug("Request to partially update Issue : {}", issueDTO);

        return issueRepository
            .findById(issueDTO.getId())
            .map(existingIssue -> {
                issueMapper.partialUpdate(existingIssue, issueDTO);

                return existingIssue;
            })
            .map(issueRepository::save)
            .map(issueMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<IssueDTO> findOne(Long id) {
        LOG.debug("Request to get Issue : {}", id);
        return issueRepository.findById(id).map(issueMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete Issue : {}", id);
        issueRepository.deleteById(id);
    }
}
