package frenchchic.metier;

import java.io.Serializable;
import java.util.Objects;

public class LignePanierId implements Serializable {

    private String numeroTransaction;
    private int numeroLigne;

    public LignePanierId() {}

    public LignePanierId(String numeroTransaction, int numeroLigne) {
        this.numeroTransaction = numeroTransaction;
        this.numeroLigne = numeroLigne;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LignePanierId other)) return false;
        return numeroLigne == other.numeroLigne
                && Objects.equals(numeroTransaction, other.numeroTransaction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numeroTransaction, numeroLigne);
    }
}