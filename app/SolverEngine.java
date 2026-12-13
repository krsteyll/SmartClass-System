import java.util.List;

// The GUI talks to the scheduling algorithms only through this interface.
interface SolverEngine {

    SolveResult solve(List<List<ClassSection>> subjects);
}
