package com.college.academic.ui;

import com.college.academic.model.SubjectAnalytics;
import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Compact, dependency-free overview chart for comparing subject pass rates. */
final class SubjectPassRateChart extends JComponent {
    private static final Color INK=new Color(25,35,61), MUTED=new Color(103,116,143), BLUE=new Color(52,91,235), TRACK=new Color(237,240,247);
    private List<SubjectAnalytics> values=List.of();

    SubjectPassRateChart() { setOpaque(false);setMinimumSize(new Dimension(280,220));setToolTipText("Subject pass rates, based on each subject's configured pass rules"); }

    void setValues(List<SubjectAnalytics> values) { this.values=List.copyOf(values);repaint(); }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int left=12,right=58,top=18,row=47,barHeight=10;
            if(values.isEmpty()) {
                g.setColor(MUTED);g.setFont(getFont().deriveFont(Font.PLAIN,12f));
                g.drawString("Add marks to see subject pass rates.",left,Math.max(top+24,getHeight()/2));return;
            }
            int shown=Math.min(values.size(),Math.max(1,(getHeight()-top-8)/row));
            for(int i=0;i<shown;i++) {
                SubjectAnalytics subject=values.get(i);int y=top+i*row;
                String name=subject.subjectCode()+"  ·  "+subject.subjectName();
                g.setFont(getFont().deriveFont(Font.BOLD,11f));g.setColor(INK);g.drawString(clip(name,Math.max(90,getWidth()-left-right)),left,y+9);
                int barWidth=Math.max(40,getWidth()-left-right);g.setColor(TRACK);g.fillRoundRect(left,y+16,barWidth,barHeight,barHeight,barHeight);
                int valueWidth=(int)Math.round(barWidth*Math.max(0,Math.min(100,subject.passPercentage()))/100.0);
                g.setColor(BLUE);if(valueWidth>0)g.fillRoundRect(left,y+16,valueWidth,barHeight,barHeight,barHeight);
                g.setFont(getFont().deriveFont(Font.PLAIN,11f));g.setColor(MUTED);g.drawString(String.format(java.util.Locale.ROOT,"%.0f%%",subject.passPercentage()),left+barWidth+9,y+25);
            }
            if(values.size()>shown){g.setFont(getFont().deriveFont(Font.PLAIN,10f));g.setColor(MUTED);g.drawString("+ "+(values.size()-shown)+" more subjects",left,top+shown*row);}
        } finally { g.dispose(); }
    }

    private String clip(String value,int width) {
        FontMetrics metrics=getFontMetrics(getFont().deriveFont(Font.BOLD,11f));
        if(metrics.stringWidth(value)<=width)return value;
        while(!value.isEmpty()&&metrics.stringWidth(value+"…")>width)value=value.substring(0,value.length()-1);
        return value.isEmpty()?"…":value+"…";
    }
}
