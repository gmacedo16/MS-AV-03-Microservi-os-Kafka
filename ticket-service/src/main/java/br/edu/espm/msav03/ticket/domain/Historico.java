package br.edu.espm.msav03.ticket.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
public class Historico {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID chamadoId;
    private String evento;
    private OffsetDateTime dataEvento;
    protected Historico() {}
    public Historico(UUID chamadoId, String evento) {
        this.chamadoId = chamadoId;
        this.evento = evento;
        this.dataEvento = OffsetDateTime.now();
    }
    public UUID getId() { return id; }
    public UUID getChamadoId() { return chamadoId; }
    public String getEvento() { return evento; }
    public OffsetDateTime getDataEvento() { return dataEvento; }
}
