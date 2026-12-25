package com.fiscalis.dao;

import com.fiscalis.domain.ConsultantClient;
import com.fiscalis.domain.Taxpayer;

import java.util.List;

/** Consultant to client links. */
public interface ClientLinkDAO {

    List<Taxpayer> findClients(String consultantId);

    boolean isLinked(String consultantId, String clientId);

    void save(ConsultantClient link);

    /** Removes only the link; the client's data stays. */
    void delete(String consultantId, String clientId);
}
