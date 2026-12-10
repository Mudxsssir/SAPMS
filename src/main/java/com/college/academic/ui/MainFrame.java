package com.college.academic.ui;

import com.college.academic.exception.DuplicateStudentException;
import com.college.academic.exception.InvalidMarksException;
import com.college.academic.model.*;
import com.college.academic.repository.AcademicRepository;
import com.college.academic.service.AnalyticsService;
import com.college.academic.service.ReportPreview;
import com.college.academic.service.ReportService;
import com.college.academic.service.ResultCalculator;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.*;

/** Main desktop workspace. All calculations and report generation live in service classes. */
public final class MainFrame extends JFrame {
    private static final Color INK=new Color(25,35,61), MUTED=new Color(103,116,143), BLUE=new Color(52,91,235);
    private static final Color SURFACE=new Color(246,248,252), LINE=new Color(224,230,240), STRIPE=new Color(249,250,253), HOVER=new Color(237,242,255);
    private final AcademicRepository repo;
    private final AnalyticsService analytics=new AnalyticsService();
    private final ReportService reports=new ReportService();
    private final DefaultTableModel studentsModel=model("ID","USN","Student name","Department","Semester","Section");
    private final DefaultTableModel subjectsModel=model("ID","Code","Subject name","Department","Semester","Internal max","External max","Pass internal","Pass external");
    private final DefaultTableModel marksModel=model("Student ID","Subject ID","Student","USN","Department","Semester","Subject","Internal","External","Total","Status");
    private final DefaultTableModel resultsModel=model("USN","Student","Department","Semester","Recorded subjects","Total","Average","Percentage","Status");
    private final DefaultTableModel subjectAnalyticsModel=model("Code","Subject","Students","Average","Highest","Lowest","Pass %");
    private final DefaultTableModel supportModel=model("USN","Student","Department","Semester","Percentage","Status");
    private final SubjectPassRateChart subjectPassRateChart=new SubjectPassRateChart();
    private final JLabel status=new JLabel("Ready");
    private final JLabel studentCount=new JLabel("0"), subjectCount=new JLabel("0"), classAverage=new JLabel("—"), supportCount=new JLabel("0");
    private final JLabel supportThresholdLabel=new JLabel();
    private JComboBox<ReportService.Type> reportChoice;
    private JComboBox<Student> individualStudentChoice;
    private JLabel reportPreviewHeading;
    private boolean loadingStudentChoice;
    private final JTabbedPane tabs=new JTabbedPane();
    private double supportThreshold=60.0;

    public MainFrame(AcademicRepository repository) {
        super("SAPMS | Student Academic Performance Management System");
        repo=repository; installTheme();
        setDefaultCloseOperation(EXIT_ON_CLOSE);setMinimumSize(new Dimension(1100,720));setSize(1280,820);setLocationRelativeTo(null);
        setLayout(new BorderLayout());add(header(),BorderLayout.NORTH);
        tabs.addTab("Overview",dashboardPanel());
        tabs.addTab("Students",studentsPanel());
        tabs.addTab("Subjects",subjectsPanel());
        tabs.addTab("Marks",marksPanel());
        tabs.addTab("Results & Reports",resultsPanel());
        tabs.setFont(new Font("Segoe UI",Font.BOLD,13));tabs.setBackground(SURFACE);tabs.setBorder(BorderFactory.createEmptyBorder(10,18,0,18));
        tabs.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
        add(tabs,BorderLayout.CENTER);
        status.setForeground(MUTED);status.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1,0,0,0,LINE),new EmptyBorder(8,16,9,16)));add(status,BorderLayout.SOUTH);
        refreshAll();
    }

    private static void installTheme() {
        try { for(UIManager.LookAndFeelInfo x:UIManager.getInstalledLookAndFeels()) if("Nimbus".equals(x.getName())){UIManager.setLookAndFeel(x.getClassName());break;} }
        catch(Exception ignored) { }
        UIManager.put("control",SURFACE);UIManager.put("Panel.background",SURFACE);UIManager.put("OptionPane.background",Color.WHITE);
        UIManager.put("OptionPane.messageForeground",INK);UIManager.put("Button.background",Color.WHITE);UIManager.put("Button.foreground",INK);
        UIManager.put("TabbedPane.selected",Color.WHITE);UIManager.put("TabbedPane.contentAreaColor",SURFACE);
        UIManager.put("TabbedPane.focus",BLUE);UIManager.put("TextField.background",Color.WHITE);UIManager.put("ComboBox.background",Color.WHITE);
    }
    private JPanel header() {
        JPanel p=new JPanel(new BorderLayout(15,0));p.setBackground(Color.WHITE);p.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,0,1,0,LINE),new EmptyBorder(14,20,14,20)));
        JPanel brand=new JPanel(new BorderLayout(10,0));brand.setOpaque(false);JLabel badge=new JLabel("SA",SwingConstants.CENTER);badge.setOpaque(true);badge.setBackground(BLUE);badge.setForeground(Color.WHITE);badge.setFont(new Font("Segoe UI",Font.BOLD,16));badge.setPreferredSize(new Dimension(42,42));
        JPanel words=new JPanel(new GridLayout(2,1));words.setOpaque(false);JLabel title=new JLabel("Academic Performance Manager");title.setFont(new Font("Segoe UI",Font.BOLD,18));title.setForeground(INK);JLabel sub=new JLabel("STUDENT ACADEMIC PERFORMANCE MANAGEMENT SYSTEM");sub.setFont(new Font("Segoe UI",Font.PLAIN,10));sub.setForeground(MUTED);words.add(title);words.add(sub);brand.add(badge,BorderLayout.WEST);brand.add(words,BorderLayout.CENTER);p.add(brand,BorderLayout.WEST);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);JButton settings=button("Support settings",false),demo=button("Load demo data",true),about=button("About",false);
        settings.addActionListener(e->settingsDialog());demo.addActionListener(e->run(()->{repo.addDemoData();refreshAll();info("Fictional demo students, subjects, and marks are ready.");}));about.addActionListener(e->info("SAPMS\nA Java 17 + Swing + SQLite learning project.\nDemo records are fictional; set your college's pass rules with your instructor."));actions.add(settings);actions.add(demo);actions.add(about);p.add(actions,BorderLayout.EAST);return p;
    }
    private JPanel dashboardPanel() {
        JPanel root=page();JPanel intro=new JPanel(new BorderLayout());intro.setOpaque(false);intro.setBorder(new EmptyBorder(12,3,16,3));
        JLabel title=new JLabel("Academic overview");title.setForeground(INK);title.setFont(new Font("Segoe UI",Font.BOLD,24));
        JLabel detail=new JLabel("A clear summary of enrollment, results, and students who may need support.");detail.setForeground(MUTED);detail.setFont(new Font("Segoe UI",Font.PLAIN,13));
        JPanel text=new JPanel(new GridLayout(2,1,0,3));text.setOpaque(false);text.add(title);text.add(detail);intro.add(text,BorderLayout.WEST);root.add(intro,BorderLayout.NORTH);
        JPanel cards=new JPanel(new GridLayout(1,4,14,0));cards.setOpaque(false);cards.setBorder(new EmptyBorder(4,0,18,0));
        cards.add(metricCard("REGISTERED STUDENTS",studentCount,"Across departments"));cards.add(metricCard("ACTIVE SUBJECTS",subjectCount,"Configured assessment rules"));cards.add(metricCard("CLASS AVERAGE",classAverage,"Complete results only"));cards.add(metricCard("NEED SUPPORT",supportCount,"Below configured threshold"));
        JPanel center=new JPanel(new BorderLayout(0,10));center.setOpaque(false);center.add(cards,BorderLayout.NORTH);
        JPanel support=new JPanel(new BorderLayout(0,8));support.setBackground(Color.WHITE);support.setBorder(cardBorder());JPanel heading=new JPanel(new BorderLayout());heading.setOpaque(false);JLabel h=new JLabel("Students to review");h.setForeground(INK);h.setFont(new Font("Segoe UI",Font.BOLD,16));supportThresholdLabel.setForeground(MUTED);supportThresholdLabel.setFont(new Font("Segoe UI",Font.PLAIN,12));heading.add(h,BorderLayout.WEST);heading.add(supportThresholdLabel,BorderLayout.EAST);support.add(heading,BorderLayout.NORTH);
        JTable table=new JTable(supportModel);styleTable(table);support.add(scroll(table),BorderLayout.CENTER);
        JLabel note=new JLabel("Only complete results are checked; students below the selected percentage are listed here.");note.setForeground(MUTED);note.setBorder(new EmptyBorder(7,0,0,0));support.add(note,BorderLayout.SOUTH);
        JPanel insights=new JPanel(new GridLayout(1,2,14,0));insights.setOpaque(false);
        JPanel subjectCard=new JPanel(new BorderLayout(0,8));subjectCard.setBackground(Color.WHITE);subjectCard.setBorder(cardBorder());JLabel subjectHeading=new JLabel("Subject pass rates");subjectHeading.setForeground(INK);subjectHeading.setFont(new Font("Segoe UI",Font.BOLD,16));JLabel subjectNote=new JLabel("Passing follows each subject's configured rules.");subjectNote.setForeground(MUTED);subjectNote.setFont(new Font("Segoe UI",Font.PLAIN,11));JPanel subjectTitle=new JPanel(new GridLayout(2,1,0,3));subjectTitle.setOpaque(false);subjectTitle.add(subjectHeading);subjectTitle.add(subjectNote);subjectCard.add(subjectTitle,BorderLayout.NORTH);subjectCard.add(subjectPassRateChart,BorderLayout.CENTER);
        insights.add(subjectCard);insights.add(support);center.add(insights,BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));actions.setOpaque(false);JButton students=button("Manage students",true),subjects=button("Manage subjects",false),marks=button("Enter marks",false),results=button("View results",false);
        students.addActionListener(e->tabs.setSelectedIndex(1));subjects.addActionListener(e->tabs.setSelectedIndex(2));marks.addActionListener(e->tabs.setSelectedIndex(3));results.addActionListener(e->tabs.setSelectedIndex(4));actions.add(students);actions.add(subjects);actions.add(marks);actions.add(results);root.add(center,BorderLayout.CENTER);root.add(actions,BorderLayout.SOUTH);return root;
    }
    private JPanel metricCard(String caption,JLabel value,String hint) {
        JPanel p=new JPanel(new BorderLayout(0,9));p.setBackground(Color.WHITE);p.setBorder(cardBorder());JLabel c=new JLabel(caption);c.setForeground(MUTED);c.setFont(new Font("Segoe UI",Font.BOLD,10));value.setForeground(INK);value.setFont(new Font("Segoe UI",Font.BOLD,28));JLabel h=new JLabel(hint);h.setForeground(MUTED);h.setFont(new Font("Segoe UI",Font.PLAIN,11));p.add(c,BorderLayout.NORTH);p.add(value,BorderLayout.CENTER);p.add(h,BorderLayout.SOUTH);return p;
    }
    private JPanel studentsPanel() {
        JTable table=table(studentsModel);JTextField search=new JTextField(15);styleInput(search);JComboBox<String> dep=departmentFilter();JComboBox<String> sem=semesterFilter();
        JButton find=button("Apply filters",true),clear=button("Clear",false),add=button("Add student",false),edit=button("Edit",false),del=button("Delete",false);
        find.addActionListener(e->run(()->fillStudents(search.getText(),filterDepartment(dep),filterSemester(sem))));
        clear.addActionListener(e->{search.setText("");dep.setSelectedIndex(0);sem.setSelectedIndex(0);run(()->fillStudents("",null,0));});
        add.addActionListener(e->studentDialog(null));edit.addActionListener(e->{Student s=selectedStudent(table);if(s!=null)studentDialog(s);});del.addActionListener(e->{Student s=selectedStudent(table);if(s!=null&&confirm("Delete "+s.name()+" and all of their marks?"))run(()->{repo.deleteStudent(s.id());refreshAll();});});
        JPanel bar=toolbar();bar.add(label("Search"));bar.add(search);bar.add(dep);bar.add(sem);bar.add(find);bar.add(clear);bar.add(Box.createHorizontalStrut(10));bar.add(add);bar.add(edit);bar.add(del);
        return tablePage(bar,table,"Filter student records by USN/name, department, and semester. USNs must be unique.");
    }
    private JPanel subjectsPanel() {
        JTable table=table(subjectsModel);JComboBox<String> dep=departmentFilter();JComboBox<String> sem=semesterFilter();JButton find=button("Apply filters",true),clear=button("Clear",false),add=button("Add subject",false),edit=button("Edit",false),del=button("Delete",false);
        find.addActionListener(e->run(()->fillSubjects(filterDepartment(dep),filterSemester(sem))));clear.addActionListener(e->{dep.setSelectedIndex(0);sem.setSelectedIndex(0);run(()->fillSubjects(null,0));});
        add.addActionListener(e->subjectDialog(null));edit.addActionListener(e->{Subject s=selectedSubject(table);if(s!=null)subjectDialog(s);});del.addActionListener(e->{Subject s=selectedSubject(table);if(s!=null&&confirm("Delete "+s.name()+" and the marks recorded for it?"))run(()->{repo.deleteSubject(s.id());refreshAll();});});
        JPanel bar=toolbar();bar.add(dep);bar.add(sem);bar.add(find);bar.add(clear);bar.add(Box.createHorizontalStrut(10));bar.add(add);bar.add(edit);bar.add(del);
        return tablePage(bar,table,"Assessment maxima and internal/external pass minimums are configurable per subject.");
    }
    private JPanel marksPanel() {
        JTable table=table(marksModel);hideFirstColumns(table,2);JButton enter=button("Enter / update marks",true),remove=button("Delete selected marks",false),refresh=button("Refresh",false);
        enter.addActionListener(e->marksDialog());refresh.addActionListener(e->refreshAll());remove.addActionListener(e->{int r=table.getSelectedRow();if(r<0){info("Select a marks row first.");return;}int modelRow=table.convertRowIndexToModel(r);if(confirm("Delete the selected marks record?"))run(()->{repo.deleteMarks(Integer.parseInt(marksModel.getValueAt(modelRow,0).toString()),Integer.parseInt(marksModel.getValueAt(modelRow,1).toString()));refreshAll();});});
        JPanel bar=toolbar();bar.add(enter);bar.add(remove);bar.add(refresh);bar.add(label("Saved marks persist in SQLite. Re-enter a student/subject to update it."));return tablePage(bar,table,"Entries outside configured ranges are rejected by both the app and database.");
    }
    private JPanel resultsPanel() {
        JTable results=table(resultsModel),subjectStats=table(subjectAnalyticsModel);
        reportChoice=new JComboBox<>(ReportService.Type.values());styleInput(reportChoice);reportChoice.setRenderer((l,v,i,s,f)->new JLabel(reportLabel(v)));
        individualStudentChoice=new JComboBox<>();styleInput(individualStudentChoice);individualStudentChoice.setRenderer((l,v,i,s,f)->new JLabel(v==null?"Select a student":v.usn()+"  |  "+v.name()));
        individualStudentChoice.setVisible(false);reportChoice.addActionListener(e->{boolean individual=reportChoice.getSelectedItem()==ReportService.Type.INDIVIDUAL_MARKSHEET;individualStudentChoice.setVisible(individual);refreshReportPreview();});
        individualStudentChoice.addActionListener(e->{if(!loadingStudentChoice&&reportChoice.getSelectedItem()==ReportService.Type.INDIVIDUAL_MARKSHEET)refreshReportPreview();});
        JButton refresh=button("Refresh",false),export=button("Export selected CSV…",true);refresh.setToolTipText("Reload all saved records and refresh the selected report and analytics.");refresh.addActionListener(e->refreshAll());export.addActionListener(e->exportCsv((ReportService.Type)reportChoice.getSelectedItem()));
        JPanel bar=toolbar();bar.add(label("Report"));bar.add(reportChoice);bar.add(individualStudentChoice);bar.add(export);bar.add(refresh);
        reportPreviewHeading=new JLabel("Class results");reportPreviewHeading.setForeground(INK);reportPreviewHeading.setFont(new Font("Segoe UI",Font.BOLD,14));
        JPanel resultBlock=tableBlock(reportPreviewHeading,results),subjectBlock=tableBlock("Subject performance",subjectStats);
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,resultBlock,subjectBlock);split.setResizeWeight(.58);split.setBorder(null);
        JPanel page=page();page.add(bar,BorderLayout.NORTH);page.add(split,BorderLayout.CENTER);return page;
    }
    private JPanel tableBlock(String title,JTable table) {
        JLabel heading=new JLabel(title);heading.setForeground(INK);heading.setFont(new Font("Segoe UI",Font.BOLD,14));return tableBlock(heading,table);
    }
    private JPanel tableBlock(JLabel heading,JTable table) {
        JPanel p=new JPanel(new BorderLayout(0,7));p.setBackground(Color.WHITE);p.setBorder(cardBorder());p.add(heading,BorderLayout.NORTH);p.add(scroll(table),BorderLayout.CENTER);return p;
    }
    private JPanel tablePage(JPanel bar,JTable table,String note) {
        JPanel p=page();p.add(bar,BorderLayout.NORTH);p.add(scroll(table),BorderLayout.CENTER);JLabel tip=new JLabel(note);tip.setForeground(MUTED);tip.setBorder(new EmptyBorder(8,2,0,2));p.add(tip,BorderLayout.SOUTH);return p;
    }

    private void studentDialog(Student old) {
        JTextField usn=new JTextField(old==null?"":old.usn()),name=new JTextField(old==null?"":old.name()),semester=new JTextField(old==null?"1":String.valueOf(old.semester())),section=new JTextField(old==null?"A":old.section());
        JComboBox<Department> dep=new JComboBox<>(Department.values());if(old!=null)dep.setSelectedItem(old.department());
        JPanel form=form("USN",usn,"Student name",name,"Department",dep,"Semester (1–8)",semester,"Section",section);
        if(JOptionPane.showConfirmDialog(this,form,old==null?"Add student":"Edit student",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        run(()->{int sem=integer(semester.getText(),"Semester");if(usn.getText().isBlank()||name.getText().isBlank()||section.getText().isBlank()||sem<1||sem>8)throw new IllegalArgumentException("Complete every field. Semester must be from 1 to 8.");repo.saveStudent(new Student(old==null?0:old.id(),usn.getText().trim(),name.getText().trim(),(Department)dep.getSelectedItem(),sem,section.getText().trim()));refreshAll();});
    }
    private void subjectDialog(Subject old) {
        JTextField code=new JTextField(old==null?"":old.code()),name=new JTextField(old==null?"":old.name()),sem=new JTextField(old==null?"1":Integer.toString(old.semester())),mi=new JTextField(old==null?"30":Integer.toString(old.maxInternal())),me=new JTextField(old==null?"70":Integer.toString(old.maxExternal())),pi=new JTextField(old==null?"12":Integer.toString(old.passInternal())),pe=new JTextField(old==null?"28":Integer.toString(old.passExternal()));
        JComboBox<Department> dep=new JComboBox<>(Department.values());if(old!=null)dep.setSelectedItem(old.department());
        JPanel form=form("Subject code",code,"Subject name",name,"Department",dep,"Semester (1–8)",sem,"Internal maximum",mi,"External maximum",me,"Internal pass minimum",pi,"External pass minimum",pe);
        if(JOptionPane.showConfirmDialog(this,form,old==null?"Add subject":"Edit subject",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        run(()->{int semester=integer(sem.getText(),"Semester"),maxI=integer(mi.getText(),"Internal maximum"),maxE=integer(me.getText(),"External maximum"),passI=integer(pi.getText(),"Internal pass minimum"),passE=integer(pe.getText(),"External pass minimum");if(code.getText().isBlank()||name.getText().isBlank()||semester<1||semester>8||maxI<1||maxE<1||passI<0||passI>maxI||passE<0||passE>maxE)throw new IllegalArgumentException("Check required fields, semester (1 to 8), assessment maxima, and pass minimums.");repo.saveSubject(new Subject(old==null?0:old.id(),code.getText().trim(),name.getText().trim(),(Department)dep.getSelectedItem(),semester,maxI,maxE,passI,passE));refreshAll();});
    }
    private void marksDialog() {
        try {
            List<Student> students=repo.students("");List<Subject> subjects=repo.subjects();
            if(students.isEmpty()||subjects.isEmpty()){info("Add at least one student and subject first.");return;}
            JComboBox<Student> student=new JComboBox<>(students.toArray(Student[]::new));student.setRenderer((l,v,i,s,f)->new JLabel(v==null?"":v.usn()+"  |  "+v.name()+"  ·  "+v.department()+" / Sem "+v.semester()));
            JComboBox<Subject> subject=new JComboBox<>();subject.setRenderer((l,v,i,s,f)->new JLabel(v==null?"":v.code()+"  |  "+v.name()+"  ·  Max "+v.maxInternal()+" + "+v.maxExternal()));
            JTextField internal=new JTextField(10),external=new JTextField(10);
            Runnable loadSubjects=()->{Student st=(Student)student.getSelectedItem();subject.removeAllItems();if(st!=null)for(Subject sb:subjects)if(sb.department()==st.department()&&sb.semester()==st.semester())subject.addItem(sb);};
            student.addActionListener(e->loadSubjects.run());subject.addActionListener(e->{Student st=(Student)student.getSelectedItem();Subject sb=(Subject)subject.getSelectedItem();if(st==null||sb==null)return;for(MarksRecord x:safeMarks())if(x.studentId()==st.id()&&x.subjectId()==sb.id()){internal.setText(Integer.toString(x.internalMarks()));external.setText(Integer.toString(x.externalMarks()));return;}internal.setText("");external.setText("");});
            loadSubjects.run();if(subject.getItemCount()==0){info("There is no subject for the selected student's department and semester.");return;}
            JPanel form=form("Student",student,"Subject",subject,"Internal marks",internal,"External marks",external);
            if(JOptionPane.showConfirmDialog(this,form,"Enter / update marks",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
            Student st=(Student)student.getSelectedItem();Subject sb=(Subject)subject.getSelectedItem();int in=integer(internal.getText(),"Internal marks"),ex=integer(external.getText(),"External marks");
            ResultCalculator.validateMarks(in,ex,sb.maxInternal(),sb.maxExternal());repo.saveMarks(st.id(),sb.id(),in,ex);refreshAll();
        } catch(Exception e) { showError(e); }
    }
    private void settingsDialog() {
        JTextField threshold=new JTextField(String.format(Locale.ROOT,"%.1f",supportThreshold),8);JPanel f=form("Flag complete results below (%)",threshold);
        if(JOptionPane.showConfirmDialog(this,f,"Academic support threshold",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        run(()->{double v=Double.parseDouble(threshold.getText().trim());if(v<0||v>100)throw new IllegalArgumentException("Enter a percentage from 0 to 100.");repo.saveSupportThreshold(v);supportThreshold=v;refreshAll();});
    }

    private void refreshAll(){
        boolean refreshed=run(()->{supportThreshold=repo.supportThreshold();fillStudents("",null,0);fillIndividualStudentChoices();fillSubjects(null,0);fillMarks();fillResults();fillDashboard();});
        if(refreshed)status.setText("Database refreshed at "+LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))+"  |  "+studentsModel.getRowCount()+" students, "+subjectsModel.getRowCount()+" subjects, "+marksModel.getRowCount()+" marks");
    }
    private void fillStudents(String search,Department department,int semester)throws SQLException {studentsModel.setRowCount(0);for(Student x:repo.students(search,department,semester))studentsModel.addRow(new Object[]{x.id(),x.usn(),x.name(),x.department(),x.semester(),x.section()});}
    private void fillSubjects(Department department,int semester)throws SQLException {subjectsModel.setRowCount(0);for(Subject x:repo.subjects(department,semester))subjectsModel.addRow(new Object[]{x.id(),x.code(),x.name(),x.department(),x.semester(),x.maxInternal(),x.maxExternal(),x.passInternal(),x.passExternal()});}
    private void fillMarks()throws SQLException {marksModel.setRowCount(0);for(MarksRecord x:repo.marks())marksModel.addRow(new Object[]{x.studentId(),x.subjectId(),x.studentName(),x.usn(),x.department(),x.semester(),x.subjectCode()+" — "+x.subjectName(),x.internalMarks(),x.externalMarks(),x.total(),x.passed()?"PASS":"FAIL"});}
    private void fillIndividualStudentChoices()throws SQLException {
        if(individualStudentChoice==null)return;
        String previous=individualStudentChoice.getSelectedItem() instanceof Student s?s.usn():null;
        loadingStudentChoice=true;individualStudentChoice.removeAllItems();
        for(Student student:repo.students(""))individualStudentChoice.addItem(student);
        if(previous!=null)for(int i=0;i<individualStudentChoice.getItemCount();i++)if(individualStudentChoice.getItemAt(i).usn().equalsIgnoreCase(previous)){individualStudentChoice.setSelectedIndex(i);break;}
        loadingStudentChoice=false;
    }
    private void refreshReportPreview(){if(reportChoice!=null)run(()->fillResults());}
    private void fillResults()throws SQLException {
        List<MarksRecord> marks=repo.marks();List<AcademicResult> results=ResultCalculator.summarize(marks);
        ReportService.Type selected=reportChoice==null?ReportService.Type.CLASS_RESULTS:(ReportService.Type)reportChoice.getSelectedItem();
        String studentUsn=individualStudentChoice!=null&&individualStudentChoice.getSelectedItem() instanceof Student s?s.usn():null;
        ReportPreview preview=reports.preview(selected,studentUsn,marks,results);
        Vector<Object> columns=new Vector<>(preview.columns());Vector<Vector<Object>> rows=new Vector<>();
        for(List<String> values:preview.rows())rows.add(new Vector<>(values));
        resultsModel.setDataVector(rows,columns);reportPreviewHeading.setText(preview.title()+"  |  "+preview.rows().size()+" records");
        subjectAnalyticsModel.setRowCount(0);for(SubjectAnalytics x:analytics.bySubject(marks))subjectAnalyticsModel.addRow(new Object[]{x.subjectCode(),x.subjectName(),x.students(),fmt(x.average()),x.highest(),x.lowest(),fmt(x.passPercentage())+"%"});
    }
    private void fillDashboard()throws SQLException {
        List<Student> students=repo.students("");List<Subject> subjects=repo.subjects();List<AcademicResult> results=ResultCalculator.summarize(repo.marks());ClassOverview overview=analytics.overview(results,supportThreshold);
        studentCount.setText(Integer.toString(students.size()));subjectCount.setText(Integer.toString(subjects.size()));classAverage.setText(fmt(overview.averagePercentage())+"%");supportCount.setText(Integer.toString(overview.needingSupport()));supportThresholdLabel.setText("Support threshold  ·  "+fmt(supportThreshold)+"%");
        subjectPassRateChart.setValues(analytics.bySubject(repo.marks()));
        supportModel.setRowCount(0);for(AcademicResult r:results)if(!r.status().equals("INCOMPLETE")&&r.percentage()<supportThreshold)supportModel.addRow(new Object[]{r.usn(),r.studentName(),r.department(),r.semester(),fmt(r.percentage())+"%",r.status()});
    }
    private void exportCsv(ReportService.Type type) {
        if(type==null)return;String key="";
        if(type==ReportService.Type.INDIVIDUAL_MARKSHEET){if(individualStudentChoice==null||!(individualStudentChoice.getSelectedItem() instanceof Student s)){info("Select a student in the report toolbar first.");return;}key=s.usn();}
        JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new java.io.File("sapms-"+type.name().toLowerCase(Locale.ROOT)+".csv"));if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        String selectedKey=key;run(()->{List<MarksRecord> marks=repo.marks();List<AcademicResult> results=ResultCalculator.summarize(marks);try(BufferedWriter writer=Files.newBufferedWriter(chooser.getSelectedFile().toPath(),StandardCharsets.UTF_8)){reports.write(type,selectedKey,marks,results,writer);}info("CSV report saved successfully.");});
    }
    private String reportLabel(ReportService.Type type){if(type==null)return "";return switch(type){case CLASS_RESULTS->"Class results";case INDIVIDUAL_MARKSHEET->"Individual student marksheet";case SUBJECT_RESULTS->"Subject-wise results";case DEPARTMENT_PERFORMANCE->"Department performance";case FAILED_STUDENTS->"Failed students";case SEMESTER_SUMMARY->"Semester summary";};}

    private static DefaultTableModel model(String...columns){return new DefaultTableModel(columns,0){@Override public boolean isCellEditable(int r,int c){return false;}};}
    private static JPanel page(){JPanel p=new JPanel(new BorderLayout(10,10));p.setBackground(SURFACE);p.setBorder(new EmptyBorder(12,14,14,14));return p;}
    private static JPanel toolbar(){JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT,7,7));p.setOpaque(false);return p;}
    private static JPanel form(Object...pairs){JPanel p=new JPanel(new GridLayout(0,2,12,10));p.setBorder(new EmptyBorder(8,4,8,4));for(int i=0;i<pairs.length;i+=2){JLabel l=new JLabel(pairs[i].toString());l.setForeground(INK);l.setFont(new Font("Segoe UI",Font.PLAIN,12));Component input=(Component)pairs[i+1];styleInput(input);p.add(l);p.add(input);}return p;}
    private static Border cardBorder(){return BorderFactory.createCompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(15,16,15,16));}
    private static JLabel label(String value){JLabel l=new JLabel(value);l.setForeground(MUTED);return l;}
    private static JButton button(String text,boolean primary){JButton b=new JButton(text);Color base=primary?BLUE:Color.WHITE;b.setFocusPainted(false);b.setFont(new Font("Segoe UI",Font.BOLD,12));b.setBackground(base);b.setForeground(primary?Color.WHITE:INK);b.setOpaque(true);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setBorder(BorderFactory.createCompoundBorder(new LineBorder(primary?BLUE:LINE,1,true),new EmptyBorder(8,13,8,13)));b.addMouseListener(new java.awt.event.MouseAdapter(){@Override public void mouseEntered(java.awt.event.MouseEvent e){if(b.isEnabled())b.setBackground(primary?new Color(40,75,207):HOVER);}@Override public void mouseExited(java.awt.event.MouseEvent e){b.setBackground(base);}});return b;}
    private static JTable table(DefaultTableModel model){JTable t=new JTable(model);styleTable(t);return t;}
    private static void hideFirstColumns(JTable t,int count){for(int i=0;i<count;i++){var c=t.getColumnModel().getColumn(i);c.setMinWidth(0);c.setMaxWidth(0);c.setPreferredWidth(0);}}
    private static void styleTable(JTable t){t.setRowHeight(34);t.setFont(new Font("Segoe UI",Font.PLAIN,12));t.setForeground(INK);t.setBackground(Color.WHITE);t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.setShowVerticalLines(false);t.setShowHorizontalLines(true);t.setIntercellSpacing(new Dimension(0,1));t.setGridColor(LINE);t.setSelectionBackground(new Color(224,232,255));t.setSelectionForeground(INK);t.setFillsViewportHeight(true);t.setAutoCreateRowSorter(true);JTableHeader h=t.getTableHeader();h.setPreferredSize(new Dimension(h.getPreferredSize().width,38));h.setFont(new Font("Segoe UI",Font.BOLD,11));h.setBackground(new Color(240,243,249));h.setForeground(INK);h.setBorder(new MatteBorder(0,0,1,0,LINE));h.setReorderingAllowed(false);t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column){Component c=super.getTableCellRendererComponent(table,value,selected,focus,row,column);if(!selected){c.setBackground(row%2==0?Color.WHITE:STRIPE);String text=value==null?"":value.toString();if(text.equals("PASS"))c.setForeground(new Color(29,126,84));else if(text.equals("FAIL"))c.setForeground(new Color(190,55,66));else if(text.equals("INCOMPLETE"))c.setForeground(new Color(164,111,19));else c.setForeground(INK);}setBorder(BorderFactory.createEmptyBorder(0,10,0,10));return c;}});}
    private static JScrollPane scroll(JTable table){JScrollPane pane=new JScrollPane(table);pane.setBorder(new LineBorder(LINE,1,true));pane.getViewport().setBackground(Color.WHITE);pane.getVerticalScrollBar().setUnitIncrement(16);return pane;}
    private static void styleInput(Component input){if(input instanceof JTextField field){field.setFont(new Font("Segoe UI",Font.PLAIN,12));field.setForeground(INK);field.setBackground(Color.WHITE);field.setBorder(BorderFactory.createCompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(7,9,7,9)));}else if(input instanceof JComboBox<?> combo){combo.setFont(new Font("Segoe UI",Font.PLAIN,12));combo.setBackground(Color.WHITE);combo.setForeground(INK);}}
    private static JComboBox<String> departmentFilter(){JComboBox<String> c=new JComboBox<>(new String[]{"Any department","CSE","AIML","ECE","MECH"});styleInput(c);return c;}
    private static JComboBox<String> semesterFilter(){String[] options=new String[9];options[0]="Any semester";for(int i=1;i<=8;i++)options[i]="Semester "+i;JComboBox<String> c=new JComboBox<>(options);styleInput(c);return c;}
    private static Department filterDepartment(JComboBox<String> c){return c.getSelectedIndex()==0?null:Department.fromText((String)c.getSelectedItem());}
    private static int filterSemester(JComboBox<String> c){return c.getSelectedIndex();}
    private static String fmt(double d){return String.format(Locale.ROOT,"%.2f",d);}
    private static int integer(String value,String field){try{return Integer.valueOf(value.trim());}catch(NumberFormatException e){throw new IllegalArgumentException(field+" must be a whole number.",e);}}
    private Student selectedStudent(JTable t){int r=t.getSelectedRow();if(r<0){info("Select a student row first.");return null;}int modelRow=t.convertRowIndexToModel(r);int id=Integer.parseInt(studentsModel.getValueAt(modelRow,0).toString());return safeStudents().stream().filter(x->x.id()==id).findFirst().orElse(null);}
    private Subject selectedSubject(JTable t){int r=t.getSelectedRow();if(r<0){info("Select a subject row first.");return null;}int modelRow=t.convertRowIndexToModel(r);int id=Integer.parseInt(subjectsModel.getValueAt(modelRow,0).toString());return safeSubjects().stream().filter(x->x.id()==id).findFirst().orElse(null);}
    private List<Student> safeStudents(){try{return repo.students("");}catch(SQLException e){showError(e);return List.of();}}
    private List<Subject> safeSubjects(){try{return repo.subjects();}catch(SQLException e){showError(e);return List.of();}}
    private List<MarksRecord> safeMarks(){try{return repo.marks();}catch(SQLException e){showError(e);return List.of();}}
    private boolean confirm(String message){return JOptionPane.showConfirmDialog(this,message,"Confirm",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)==JOptionPane.YES_OPTION;}
    private void info(String message){JOptionPane.showMessageDialog(this,message,"SAPMS",JOptionPane.INFORMATION_MESSAGE);}
    private boolean run(Checked action){try{action.run();status.setText("Ready  ·  Database: database/academic_management.db");return true;}catch(Exception e){status.setText("Action needs attention: "+e.getMessage());showError(e);return false;}}
    private void showError(Exception e){String message=e.getMessage()==null?e.toString():e.getMessage();JOptionPane.showMessageDialog(this,message,"SAPMS — Please check this entry",JOptionPane.ERROR_MESSAGE);}
    @FunctionalInterface private interface Checked{void run()throws Exception;}
}
