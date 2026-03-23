package run_multi_files;

public class Individual implements Comparable<Individual> {
    public int[] chromosome;
    public int cost;

    public Individual(int[] chromosome, int[][] costMatrix) {
        this.chromosome = chromosome.clone();
        this.cost = calculateCost(this.chromosome, costMatrix);
    }

    private int calculateCost(int[] chromo, int[][] costMatrix) {
        int totalCost = 0;
        int numCities = chromo.length;
        for (int i = 0; i < numCities - 1; i++) {
            totalCost += costMatrix[chromo[i]][chromo[i + 1]];
        }
        return totalCost + costMatrix[chromo[numCities - 1]][chromo[0]];
    }

    @Override
    public int compareTo(Individual other) {
        return Integer.compare(this.cost, other.cost);
    }
}