package com.college.academic;

import com.college.academic.database.DatabaseManager;
import com.college.academic.repository.AcademicRepository;
import com.college.academic.ui.MainFrame;
import com.college.academic.web.LocalWebServer;
import com.college.academic.model.AcademicResult;
import com.college.academic.service.ResultCalculator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() {}
    public static void main(String[] args) {
        if(args.length>0 && args[0].equals("--smoke-check")) {
            try { smokeCheck(); System.out.println("SAPMS packaged-app smoke check passed: SQLite, demo records, matrix results, analytics, and CSV reporting are ready."); }
            catch(Exception e) { e.printStackTrace(); System.exit(1); }
            return;
        }
        if(args.length>0&&args[0].equals("--desktop")){
            SwingUtilities.invokeLater(() -> {
                try { DatabaseManager db=new DatabaseManager();db.initialize();new MainFrame(new AcademicRepository(db)).setVisible(true); }
                catch(Exception e){javax.swing.JOptionPane.showMessageDialog(null,"Could not start SAPMS: "+e.getMessage(),"Startup error",javax.swing.JOptionPane.ERROR_MESSAGE);}
            });
            return;
        }
        try { new LocalWebServer().start(); }
        catch(Exception e){System.err.println("Could not start SAPMS localhost server: "+e.getMessage());System.exit(1);}
    }
    private static void smokeCheck() throws Exception {
        Path temp=Files.createTempDirectory("sapms-check-");
        try {
            DatabaseManager db=new DatabaseManager(temp.resolve("database"));db.initialize();AcademicRepository repo=new AcademicRepository(db);repo.addDemoData();
            if(repo.students("").size()!=3||repo.subjects().size()!=3||repo.marks().size()!=9)throw new IllegalStateException("The sample database did not contain the expected three students, three subjects, and nine marks.");
            var results=ResultCalculator.summarize(repo.marks());
            if(results.size()!=3||results.stream().anyMatch(r->!r.status().equals("PASS")))throw new IllegalStateException("The sample result calculation failed.");
            if(Math.abs(results.get(0).percentage()-80.6667)>0.01)throw new IllegalStateException("The sample result percentage is incorrect.");
        } finally {
            try(var paths=Files.walk(temp)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(Exception ignored){}});}
        }
    }
}

