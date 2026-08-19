package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.CardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CardListEntityMapper {

    private final CardEntityMapper cardEntityMapper;

    public CardListEntityMapper(CardEntityMapper cardEntityMapper){
        this.cardEntityMapper = cardEntityMapper;
    }

    public CardListEntity toEntity(CardList cardList, BoardEntity boardEntity) {
        CardListEntity entity = new CardListEntity(
                cardList.getId().value(),
                cardList.getTitle(),
                cardList.getMaxSize(),
                cardList.isUndroppable(),
                null,
                boardEntity
        );

        List<CardEntity> cards = cardList.getCards().stream()
                .map(card -> cardEntityMapper.toEntity(card, entity))
                .toList();
        entity.setCards(cards);

        return entity;
    }

    public CardList toDomain(CardListEntity entity) {
        return CardList.reconstitute(
                CardListId.of(entity.getId()),
                entity.getTitle(),
                entity.getMaxSize(),
                entity.isUndroppeable(),
                entity.getCards().stream().map(cardEntityMapper::toDomain).toList()
        );
    }

}
