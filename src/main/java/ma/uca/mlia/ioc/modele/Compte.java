package ma.uca.mlia.ioc.modele;

public class Compte {

    private final String numero;
    private double solde;

    public Compte(String numero, double soldeInitial) {
        this.numero = numero;
        this.solde = soldeInitial;
    }

    public String getNumero() {
        return numero;
    }

    public double getSolde() {
        return solde;
    }

    public void debiter(double montant) {
        if (montant <= 0) {
            throw new IllegalArgumentException("Montant invalide : " + montant);
        }
        if (montant > solde) {
            throw new IllegalStateException("Solde insuffisant sur " + numero);
        }
        solde -= montant;
    }

    public void crediter(double montant) {
        if (montant <= 0) {
            throw new IllegalArgumentException("Montant invalide : " + montant);
        }
        solde += montant;
    }

    @Override
    public String toString() {
        return String.format("Compte{%s, solde=%.2f}", numero, solde);
    }
}
