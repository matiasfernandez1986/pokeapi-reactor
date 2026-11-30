package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Ability;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

public class CapturePokemonUseCase {
    private final PokemonSpeciesPort speciesPort;
    private final StorageUnitOfWork storageUnitOfWork;
    private final PokemonStorageService storage = new PokemonStorageService();
    private final PokemonIdGenerator idGenerator;
    private final CaptureDateProvider captureDateProvider;
    private final TrainerRepository trainerRepository;

    public CapturePokemonUseCase(
            PokemonSpeciesPort speciesPort,
            StorageUnitOfWork storageUnitOfWork,
            PokemonIdGenerator idGenerator,
            CaptureDateProvider captureDateProvider,
            TrainerRepository trainerRepository) {
        this.speciesPort = speciesPort;
        this.storageUnitOfWork = storageUnitOfWork;
        this.idGenerator = idGenerator;
        this.captureDateProvider = captureDateProvider;
        this.trainerRepository = trainerRepository;
    }

    public Mono<Pokemon> capture(CapturePokemonCommand command) {
        TrainerId original = new TrainerId(java.util.UUID.fromString(command.originalTrainerId()));
        return capture(command, original, false);
    }

    public Mono<Pokemon> capture(CapturePokemonCommand command, TrainerId ownerTrainerId) {
        return capture(command, ownerTrainerId, true);
    }

    private Mono<Pokemon> capture(CapturePokemonCommand command, TrainerId ownerTrainerId, boolean explicitOwner) {
        TrainerId trainerId = new TrainerId(java.util.UUID.fromString(command.originalTrainerId()));
        Mono<?> ownerCheck = explicitOwner
                ? trainerRepository.findById(ownerTrainerId)
                    .switchIfEmpty(Mono.error(new DomainException("Unknown owner trainer id: " + ownerTrainerId.value())))
                : Mono.empty();
        return ownerCheck.then(Mono.defer(() -> trainerRepository.findById(trainerId)))
                .switchIfEmpty(Mono.error(new DomainException("Unknown trainer id: " + trainerId.value())))
                .then(Mono.defer(() -> speciesPort.validateResources(
                        command.speciesId(), command.abilityId(), command.moveIds(),
                        command.equippedItem() == null ? null : command.equippedItem().id().value(),
                        command.pokeballId(), command.originLocationId())))
                .then(Mono.defer(() -> speciesPort.findById(command.speciesId())))
                .switchIfEmpty(Mono.error(new DomainException("Unknown species id: " + command.speciesId())))
                .flatMap(species -> {
                    Pokemon pokemon = new Pokemon(
                            idGenerator.nextId(), ownerTrainerId, species,
                            new IndividualValues(command.individualValues()),
                            new EffortValues(command.effortValues()), command.nature(),
                            new Ability(new ExternalResourceId(command.abilityId())),
                            command.gender(), new Shiny(command.shiny()),
                            new CaptureMetadata(trainerId, new ExternalResourceId(command.pokeballId()),
                                    captureDateProvider.today(), command.initialLevel(),
                                    new ExternalResourceId(command.originLocationId())),
                            new MoveSet(command.moveIds().stream().map(ExternalResourceId::new)
                                    .collect(java.util.stream.Collectors.toList())),
                            command.equippedItem(), StorageLocation.ACTIVE_TEAM, 0);
                    return storageUnitOfWork.execute(session -> (explicitOwner ? session.findAll(ownerTrainerId) : session.findAll()).collectList()
                            .map(occupants -> storage.assignCapture(pokemon, occupants))
                            .flatMap(session::insert));
                });
    }

    public static final class CapturePokemonCommand {
        private final int speciesId, abilityId;
        private final Map<Stat, Integer> individualValues, effortValues;
        private final Nature nature;
        private final Gender gender;
        private final boolean shiny;
        private final String originalTrainerId;
        private final int pokeballId;
        private final int initialLevel;
        private final int originLocationId;
        private final List<Integer> moveIds;
        private final EquippedItem equippedItem;

        public CapturePokemonCommand(
                int speciesId,
                int abilityId,
                Map<Stat, Integer> ivs,
                Map<Stat, Integer> evs,
                Nature nature,
                Gender gender,
                boolean shiny,
                String originalTrainerId,
                int pokeballId,
                int initialLevel,
                int originLocationId,
                List<Integer> moveIds,
                EquippedItem item) {
            this.speciesId = speciesId;
            this.abilityId = abilityId;
            this.individualValues = ivs;
            this.effortValues = evs;
            this.nature = nature;
            this.gender = gender;
            this.shiny = shiny;
            this.originalTrainerId = originalTrainerId;
            this.pokeballId = pokeballId;
            this.initialLevel = initialLevel;
            this.originLocationId = originLocationId;
            this.moveIds = moveIds;
            this.equippedItem = item;
        }

        public int speciesId() {
            return speciesId;
        }

        public int abilityId() {
            return abilityId;
        }

        public Map<Stat, Integer> individualValues() {
            return individualValues;
        }

        public Map<Stat, Integer> effortValues() {
            return effortValues;
        }

        public Nature nature() {
            return nature;
        }

        public Gender gender() {
            return gender;
        }

        public boolean shiny() {
            return shiny;
        }

        public String originalTrainerId() {
            return originalTrainerId;
        }

        public int pokeballId() {
            return pokeballId;
        }

        public int initialLevel() {
            return initialLevel;
        }

        public int originLocationId() {
            return originLocationId;
        }

        public List<Integer> moveIds() {
            return moveIds;
        }

        public EquippedItem equippedItem() {
            return equippedItem;
        }
    }
}
