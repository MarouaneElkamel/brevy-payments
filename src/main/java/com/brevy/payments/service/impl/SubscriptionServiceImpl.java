package com.brevy.payments.service.impl;

import com.brevy.payments.domain.Subscription;
import com.brevy.payments.repository.SubscriptionRepository;
import com.brevy.payments.service.SubscriptionService;
import com.brevy.payments.service.dto.SubscriptionDTO;
import com.brevy.payments.service.mapper.SubscriptionMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.brevy.payments.domain.Subscription}.
 */
@Service
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private static final Logger LOG = LoggerFactory.getLogger(SubscriptionServiceImpl.class);

    private final SubscriptionRepository subscriptionRepository;

    private final SubscriptionMapper subscriptionMapper;

    public SubscriptionServiceImpl(SubscriptionRepository subscriptionRepository, SubscriptionMapper subscriptionMapper) {
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionMapper = subscriptionMapper;
    }

    @Override
    public SubscriptionDTO save(SubscriptionDTO subscriptionDTO) {
        LOG.debug("Request to save Subscription : {}", subscriptionDTO);
        Subscription subscription = subscriptionMapper.toEntity(subscriptionDTO);
        subscription = subscriptionRepository.save(subscription);
        return subscriptionMapper.toDto(subscription);
    }

    @Override
    public SubscriptionDTO update(SubscriptionDTO subscriptionDTO) {
        LOG.debug("Request to update Subscription : {}", subscriptionDTO);
        Subscription subscription = subscriptionMapper.toEntity(subscriptionDTO);
        subscription = subscriptionRepository.save(subscription);
        return subscriptionMapper.toDto(subscription);
    }

    @Override
    public Optional<SubscriptionDTO> partialUpdate(SubscriptionDTO subscriptionDTO) {
        LOG.debug("Request to partially update Subscription : {}", subscriptionDTO);

        return subscriptionRepository
            .findById(subscriptionDTO.getId())
            .map(existingSubscription -> {
                subscriptionMapper.partialUpdate(existingSubscription, subscriptionDTO);

                return existingSubscription;
            })
            .map(subscriptionRepository::save)
            .map(subscriptionMapper::toDto);
    }

    /**
     *  Get all the subscriptions where Transaction is {@code null}.
     *  @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<SubscriptionDTO> findAllWhereTransactionIsNull() {
        LOG.debug("Request to get all subscriptions where Transaction is null");
        return StreamSupport.stream(subscriptionRepository.findAll().spliterator(), false)
            .filter(subscription -> subscription.getTransaction() == null)
            .map(subscriptionMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SubscriptionDTO> findOne(Long id) {
        LOG.debug("Request to get Subscription : {}", id);
        return subscriptionRepository.findById(id).map(subscriptionMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete Subscription : {}", id);
        subscriptionRepository.deleteById(id);
    }
}
