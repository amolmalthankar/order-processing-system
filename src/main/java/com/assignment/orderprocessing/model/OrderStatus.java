package com.assignment.orderprocessing.model;

import java.util.Set;

public enum OrderStatus {
    PENDING {
        @Override
        public Set<OrderStatus> nextStates() {
            return Set.of(PROCESSING, CANCELLED);
        }
    },
    PROCESSING {
        @Override
        public Set<OrderStatus> nextStates() {
            return Set.of(SHIPPED);
        }
    },
    SHIPPED {
        @Override
        public Set<OrderStatus> nextStates() {
            return Set.of(DELIVERED);
        }
    },
    DELIVERED {
        @Override
        public Set<OrderStatus> nextStates() {
            return Set.of();
        }
    },
    CANCELLED {
        @Override
        public Set<OrderStatus> nextStates() {
            return Set.of();
        }
    };

    public abstract Set<OrderStatus> nextStates();

    public boolean canTransitionTo(OrderStatus target) {
        return nextStates().contains(target);
    }
}
