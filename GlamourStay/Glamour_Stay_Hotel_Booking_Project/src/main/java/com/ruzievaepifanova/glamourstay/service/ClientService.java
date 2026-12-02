package com.ruzievaepifanova.glamourstay.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruzievaepifanova.glamourstay.exception.BusinessRuleException;
import com.ruzievaepifanova.glamourstay.model.dto.ClientRequest;
import com.ruzievaepifanova.glamourstay.model.dto.ClientResponse;
import com.ruzievaepifanova.glamourstay.model.entity.Client;
import com.ruzievaepifanova.glamourstay.repository.ClientRepository;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class ClientService {
    private final ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> findAll() {
        return clientRepository.findAll().stream()
                .sorted(Comparator.comparing(Client::getFullName))
                .map(this::toResponse)
                .toList();
    }

    public ClientResponse create(ClientRequest request) {
        if (clientRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new BusinessRuleException("Клиент с таким email уже существует");
        }
        Client client = new Client(request.fullName(), request.email());
        return toResponse(clientRepository.save(client));
    }

    private ClientResponse toResponse(Client client) {
        return new ClientResponse(client.getId(), client.getFullName(), client.getEmail());
    }
}
