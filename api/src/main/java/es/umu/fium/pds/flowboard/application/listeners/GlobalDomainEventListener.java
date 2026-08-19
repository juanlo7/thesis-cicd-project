package es.umu.fium.pds.flowboard.application.listeners;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.GlobalHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Listener de aplicación: GlobalDomainEventListener
// Flujo:
// - BoardServiceImpl publica el evento con ApplicationEventPublisher.
// - Spring invoca onDomainEvent() automáticamente.
// - Se crea una GlobalHistoryEntry a partir del evento.
// - Se persiste en el repositorio.

@Component
public class GlobalDomainEventListener {

    private static final Logger log = LoggerFactory.getLogger(GlobalDomainEventListener.class);


    private final GlobalHistoryRepository historyRepository;

    public GlobalDomainEventListener(GlobalHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @EventListener
    public void onDomainEvent(DomainEvent event) {
        try {
            log.debug("Evento recibido: {} — {}", event.getEventType(), event.buildDescription());
            GlobalHistoryEntry entry = new GlobalHistoryEntry(event);
            historyRepository.save(entry);
            log.info("Historial actualizado: {}", entry.getDescription());
        } catch (Exception ex) {
            log.error("Error guardando historial para evento {}: {}", event.getEventType(), ex.getMessage(), ex);
        }
    }


}
