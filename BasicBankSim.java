package application;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Stack;

public class BasicBankSim {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LoginPage::new);
    }

    /* ───────────── in‑memory data ───────────── */
    static final List<Customer>    CUSTOMERS    = new ArrayList<>();
    static final List<Transaction> TRANSACTIONS = new ArrayList<>();
    static final Stack<String>     ALERT_STACK  = new Stack<>();
    static final Map<Integer,String> WARNINGS   = new HashMap<>();

    static {
        String[] names = {"Priya Sharma","Rahul Verma","Ayesha Khan","Kunal Patel","Sneha Iyer",
                          "Arjun Rao","Meera Nair","Vikram Singh","Pooja Desai","Rohan Gupta"};
        for (int i = 0; i < names.length; i++) {
            CUSTOMERS.add(new Customer(
                    1000 + i,
                    names[i],
                    names[i].toLowerCase().replace(" ",".") + "@mail.com",
                    "+91‑90" + (i + 10) + "123456",
                    "Mumbai, India"));
        }
    }

    // domain //
    static class Customer {
        final int id;
        final String name, email, phone, address;
        final LocalDate joined = LocalDate.now().minusDays(ThreadLocalRandom.current().nextInt(30));
        boolean isFrozen = false;

        Customer(int i, String n, String e, String p, String a) {
            id = i; name = n; email = e; phone = p; address = a;
        }
    }

    enum TxType { DEPOSIT, WITHDRAWAL, PURCHASE, TRANSFER }

    static class Transaction {
        final long id;
        final int custId;
        final TxType type;
        final double amount;
        final LocalDateTime ts = LocalDateTime.now();
        String alert = "";
        int risk = 10;

        Transaction(long i, int cid, TxType t, double amt) {
            id = i; custId = cid; type = t; amount = amt;
        }
    }

    // rules //
    static class FraudEngine {
        private static final double HIGH = 1_00_000;
        private static final int RAPID_TX_THRESHOLD = 3;
        private static final Duration RAPID_TX_WINDOW = Duration.ofMinutes(5);
        
        static void eval(Transaction tx) {
            tx.alert = "";
            tx.risk = 10;
            
            if (tx.amount >= HIGH) { 
                tx.alert = "High‑value"; 
                tx.risk += 40; 
            }
            
            long rapidTxCount = TRANSACTIONS.stream()
                .filter(t -> t.custId == tx.custId)
                .filter(t -> Duration.between(t.ts, tx.ts).compareTo(RAPID_TX_WINDOW) <= 0)
                .count();
                
            if (rapidTxCount >= RAPID_TX_THRESHOLD) {
                tx.alert += (tx.alert.isEmpty() ? "" : " | ") + 
                           "Rapid transactions (" + rapidTxCount + " in 5 mins)";
                tx.risk += 30;
            }
            
            tx.risk = Math.min(tx.risk, 100);
            
            if (!tx.alert.isEmpty()) {
                ALERT_STACK.push(tx.ts.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    + "  " + tx.alert + " (“" + getCust(tx.custId).name + "”)");
            }
        }
    }

    /* ───────────── login ───────────── */
    static class LoginPage extends JFrame {
        LoginPage() {
            setTitle("Login");
            setSize(350,200);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(EXIT_ON_CLOSE);
            
            JPanel mainPanel = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 5, 5, 5);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            
            JLabel uLabel = new JLabel("Username:");
            JTextField tfU = new JTextField(15);
            
            JLabel pLabel = new JLabel("Password:");
            JPasswordField tfP = new JPasswordField(15);
            
            JButton btn = new JButton("Login");
            btn.setPreferredSize(new Dimension(100, 30));
            
            gbc.gridx = 0;
            gbc.gridy = 0;
            mainPanel.add(uLabel, gbc);
            
            gbc.gridx = 1;
            mainPanel.add(tfU, gbc);
            
            gbc.gridx = 0;
            gbc.gridy = 1;
            mainPanel.add(pLabel, gbc);
            
            gbc.gridx = 1;
            mainPanel.add(tfP, gbc);
            
            gbc.gridx = 0;
            gbc.gridy = 2;
            gbc.gridwidth = 2;
            gbc.fill = GridBagConstraints.CENTER;
            mainPanel.add(btn, gbc);
            
            btn.addActionListener(e -> {
                if ("admin".equals(tfU.getText()) &&
                    "admin123".equals(new String(tfP.getPassword()))) {
                    dispose(); 
                    new WelcomePage();
                } else {
                    JOptionPane.showMessageDialog(this,"Invalid credentials",
                                                "Error",JOptionPane.ERROR_MESSAGE);
                }
            });
            
            add(mainPanel);
            setVisible(true);
        }
    }

    // welcome page ───────────── //
    static class WelcomePage extends JFrame {
        WelcomePage() {
            setTitle("Bank Fraud Detection System");
            setExtendedState(JFrame.MAXIMIZED_BOTH);
            setDefaultCloseOperation(EXIT_ON_CLOSE);
            
            JPanel mainPanel = new JPanel(new GridBagLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2d = (Graphics2D) g;
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    GradientPaint gp = new GradientPaint(
                        0, 0, new Color(0, 51, 102), 
                        getWidth(), getHeight(), new Color(0, 153, 204));
                    g2d.setPaint(gp);
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                }
            };
            
            JPanel contentPanel = new JPanel();
            contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
            contentPanel.setOpaque(false);
            
            JLabel titleLabel = new JLabel("BANK FRAUD BUSTERS");
            titleLabel.setFont(new Font("Arial", Font.BOLD, 48));
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JLabel subtitleLabel = new JLabel("From OTPs to Alerts: Securing the Common Man's Bank Account");
            subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 24));
            subtitleLabel.setForeground(Color.WHITE);
            subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JButton continueButton = new JButton("ENTER DASHBOARD");
            continueButton.setFont(new Font("Arial", Font.BOLD, 20));
            continueButton.setBackground(new Color(0, 102, 204));
            continueButton.setForeground(Color.WHITE);
            continueButton.setBorder(BorderFactory.createEmptyBorder(15, 40, 15, 40));
            continueButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            continueButton.addActionListener(e -> {
                dispose();
                new AdminWindow();
            });
            
            contentPanel.add(Box.createVerticalGlue());
            contentPanel.add(titleLabel);
            contentPanel.add(Box.createRigidArea(new Dimension(0, 20)));
            contentPanel.add(subtitleLabel);
            contentPanel.add(Box.createRigidArea(new Dimension(0, 50)));
            contentPanel.add(continueButton);
            contentPanel.add(Box.createVerticalGlue());
            
            mainPanel.add(contentPanel);
            add(mainPanel);
            
            setVisible(true);
        }
    }

    //admin window //
    static class AdminWindow extends JFrame {
        private final DefaultTableModel model = new DefaultTableModel(
                new Object[]{"TX ID","Name","Type","Amount","Time","Alert","Risk","CID"}, 0);
        private final JTable table = new JTable(model);
        private final TableRowSorter<TableModel> sorter = new TableRowSorter<>(model);
        private final JTextArea alerts = new JTextArea(5,30);
        private final JTextField search = new JTextField(15);
        private final JComboBox<String> filter =
                new JComboBox<>(new String[]{"All","Alerted","No Alert","Frozen Accounts"});

        AdminWindow() {
            setTitle("Admin – Fraud Simulator");
            setSize(1200,650);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout());
            setDefaultCloseOperation(EXIT_ON_CLOSE);

            JToolBar bar = new JToolBar();
            JButton bAdd = new JButton("➕ Add Tx");
            JButton bProf = new JButton("View Profile");
            JButton bPort = new JButton("Customer Portal");
            bar.add(bAdd); bar.add(bProf); bar.add(bPort);
            bar.add(Box.createHorizontalGlue());

            JPanel fl = new JPanel(new FlowLayout(FlowLayout.LEFT));
            fl.add(new JLabel("Search:")); fl.add(search);
            fl.add(new JLabel(" | Filter:")); fl.add(filter);

            add(new JPanel(new BorderLayout()) {{
                    add(bar,BorderLayout.NORTH);
                    add(fl,BorderLayout.SOUTH);
            }}, BorderLayout.NORTH);

            table.setRowSorter(sorter);
            table.setRowHeight(22);
            table.setDefaultRenderer(Object.class,new RiskRenderer());
            table.getColumnModel().getColumn(7).setMinWidth(0);
            table.getColumnModel().getColumn(7).setMaxWidth(0);
            table.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount()==2) showProfile();
                }});
            add(new JScrollPane(table), BorderLayout.CENTER);

            alerts.setEditable(false);
            add(new JScrollPane(alerts), BorderLayout.SOUTH);

            search.getDocument().addDocumentListener(new Doc(this::applyFilters));
            filter.addActionListener(e -> applyFilters());

            bAdd.addActionListener(e -> manualTx());
            bProf.addActionListener(e -> showProfile());
            bPort.addActionListener(e -> showPortal());

            new javax.swing.Timer(45, e -> {
                if (TRANSACTIONS.size() >= 100) return;
                Customer c = CUSTOMERS.get(ThreadLocalRandom.current()
                                  .nextInt(CUSTOMERS.size()));
                if (c.isFrozen) return;
                addTx(c, TxType.values()[ThreadLocalRandom.current().nextInt(4)],  //here i am generating 100 feeded data with random amount
                      ThreadLocalRandom.current().nextDouble(50_000,100_000));
            }) {{ setInitialDelay(1500); start(); }};

            setVisible(true);
        }

        private void addTx(Customer c, TxType t, double amt) {
            amt = Math.round(amt);
            Transaction tx = new Transaction(System.nanoTime(), c.id, t, amt);
            FraudEngine.eval(tx); 
            TRANSACTIONS.add(tx);

            model.addRow(new Object[]{
                    tx.id, c.name, tx.type, "₹"+(int)amt,
                    tx.ts.format(DateTimeFormatter.ofPattern("HH:mm:ss")),  // stack used to store the alerts in lifo manner like emails
                    tx.alert, tx.risk, c.id});

            List<String> alertsList = new ArrayList<>(ALERT_STACK);
            Collections.reverse(alertsList);
            alerts.setText(String.join("\n", alertsList));
        }

        private void applyFilters() {
            String q = search.getText().toLowerCase();
            sorter.setRowFilter(new RowFilter<TableModel,Object>() {
                public boolean include(Entry<? extends TableModel,?> e) {
                    String name = e.getStringValue(1).toLowerCase();
                    String alert = e.getStringValue(5);
                    int custId = Integer.parseInt(e.getStringValue(7));
                    Customer c = getCust(custId);

                    if (!q.isEmpty() && !name.contains(q)) return false;
                    return switch ((String)filter.getSelectedItem()) {
                        case "Alerted" -> !alert.isEmpty();
                        case "No Alert" -> alert.isEmpty();
                        case "Frozen Accounts" -> c.isFrozen;
                        default -> true;
                    };
                }});
        }

        private void manualTx() {
            JDialog d = new JDialog(this,"Manual Tx",true);
            d.setSize(380,250); 
            d.setLocationRelativeTo(this); 
            d.setLayout(null);

            JTextField nm = new JTextField();
            JTextField amt = new JTextField();
            JComboBox<TxType> tp = new JComboBox<>(TxType.values());

            nm.setBounds(150,30,200,25);
            amt.setBounds(150,70,200,25);
            tp.setBounds(150,110,200,25);

            d.add(label("Customer:", 30,30)); d.add(nm);
            d.add(label("Amount (₹):",30,70)); d.add(amt);
            d.add(label("Type:", 30,110)); d.add(tp);

            JButton add = new JButton("Add");
            add.setBounds(130,160,100,30);
            add.addActionListener(e -> {
                try {
                    String name = nm.getText().trim();
                    double a = Double.parseDouble(amt.getText());
                    if (name.isEmpty() || a <= 0) throw new Exception();

                    Customer c = CUSTOMERS.stream()
                               .filter(x -> x.name.equalsIgnoreCase(name))
                               .findFirst()
                               .orElseGet(() -> {
                                   Customer nc = new Customer(
                                           1000 + CUSTOMERS.size(), name,
                                           name.toLowerCase().replace(" ",".") + "@mail.com",
                                           "+91‑9000000000","Unknown");
                                   CUSTOMERS.add(nc); 
                                   return nc;
                               });
                    
                    if (c.isFrozen) {
                        JOptionPane.showMessageDialog(d, "Cannot add transaction - account is frozen!");
                        return;
                    }
                    
                    addTx(c,(TxType)tp.getSelectedItem(),a);
                    d.dispose();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(d,"Invalid input.");
                }
            });
            d.add(add); 
            d.setVisible(true);
        }

        private void showProfile() {
            int r = table.getSelectedRow();
            if (r==-1) { 
                JOptionPane.showMessageDialog(this,"Select row."); 
                return; 
            }
            Customer c = getCust((int)model.getValueAt(
                              table.convertRowIndexToModel(r),7));
            long txs = TRANSACTIONS.stream().filter(t->t.custId==c.id).count();
            long als = TRANSACTIONS.stream().filter(t->t.custId==c.id&&!t.alert.isEmpty()).count();
            new ProfileDialog(this,c,txs,als).setVisible(true);
        }

        private void showPortal() {
            int r = table.getSelectedRow();
            if (r==-1) { 
                JOptionPane.showMessageDialog(this,"Select row."); 
                return; 
            }
            new CustomerPortal(getCust((int)model.getValueAt(
                                   table.convertRowIndexToModel(r),7))).setVisible(true);
        }

        private JLabel label(String s, int x, int y) {
            JLabel l = new JLabel(s); 
            l.setBounds(x,y,110,25); 
            return l;
        }
    }

    // risk renderer //
    static class RiskRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s, boolean f, int r, int c) {
            Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
            int risk = Integer.parseInt(
                    t.getModel().getValueAt(t.convertRowIndexToModel(r),6).toString());
            Color base = risk<30 ? new Color(220,255,220)
                       : risk<60 ? new Color(255,255,200)
                       : new Color(255,220,220);
            comp.setBackground(s ? new Color(180,220,255) : base);
            return comp;
        }
    }

    //profile dialog //
    static class ProfileDialog extends JDialog {
        ProfileDialog(JFrame parent, Customer c, long txs, long als) {
            super(parent,"Profile",true);
            setUndecorated(true);
            setSize(420,340);
            setLocationRelativeTo(parent);
            setLayout(null);

            JPanel card = new JPanel(null);
            card.setBounds(10,10,400,320);
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createLineBorder(new Color(0,120,215),2));
            add(card);

            card.add(avatar(c));

            int x = 130;
            card.add(lbl(c.name,x,30,18,true));
            card.add(lbl("📧 "+c.email,x,60));
            card.add(lbl("📱 "+c.phone,x,78));
            card.add(lbl("📍 "+c.address,x,96));
            card.add(lbl("📅 Since: "+c.joined,x,114,13,false));
            JLabel status = lbl(c.isFrozen?"❄️ Account Frozen":"✅ Active",x,134,14,true);
            status.setForeground(c.isFrozen?Color.RED:new Color(0,128,0));
            card.add(status);

            card.add(metric("Transactions: "+txs,45));
            card.add(metric("Alerts: "+als,235));

            JButton freeze = new JButton(c.isFrozen?"Unfreeze":"Freeze");
            freeze.setBounds(30,230,120,30);
            freeze.setBackground(new Color(180,40,40)); 
            freeze.setForeground(Color.WHITE);
            freeze.addActionListener(e -> {
                c.isFrozen = !c.isFrozen;
                freeze.setText(c.isFrozen?"Unfreeze":"Freeze");
                status.setText(c.isFrozen?"❄️ Account Frozen":"✅ Active");
                status.setForeground(c.isFrozen?Color.RED:new Color(0,128,0));
            });
            card.add(freeze);

            JButton warn = new JButton("✉ Send Warning");
            warn.setBounds(150,230,140,30);
            warn.setBackground(new Color(255,140,0)); 
            warn.setForeground(Color.WHITE);
            warn.addActionListener(e -> {
                String msg = JOptionPane.showInputDialog(this,"Enter warning message:");
                if (msg!=null && !msg.trim().isEmpty()) {
                    WARNINGS.put(c.id,msg.trim());
                    JOptionPane.showMessageDialog(this,"Warning sent!");
                }
            });
            card.add(warn);

            JButton close = new JButton("Close");
            close.setBounds(310,230,70,30);
            close.setBackground(new Color(0,102,204)); 
            close.setForeground(Color.WHITE);
            close.addActionListener(e -> dispose()); 
            card.add(close);
        }

        private JPanel avatar(Customer c) {
            JPanel p = new JPanel() {
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D)g;
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                      RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0,120,215)); 
                    g2.fillOval(0,0,80,80);
                    g2.setColor(Color.WHITE);
                    g2.setFont(getFont().deriveFont(Font.BOLD,32f));
                    String ch = String.valueOf(c.name.charAt(0));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(ch,(80-fm.stringWidth(ch))/2,
                                   (80+fm.getAscent())/2-4);
                }};
            p.setBounds(30,30,80,80); 
            p.setOpaque(false); 
            return p;
        }
        
        private JLabel lbl(String s, int x, int y) { 
            return lbl(s,x,y,13,false); 
        }
        
        private JLabel lbl(String s, int x, int y, int sz, boolean bold) {
            JLabel l = new JLabel(s); 
            l.setBounds(x,y,260,18);
            l.setFont(l.getFont().deriveFont(bold?Font.BOLD:Font.PLAIN,(float)sz));
            return l;
        }
        
        private JLabel metric(String s, int x) {
            JLabel l = new JLabel(s); 
            l.setBounds(x,180,150,20);
            l.setForeground(s.startsWith("Trans")?new Color(0,128,0)
                                               :new Color(220,20,60));
            return l;
        }
    }

    // customer portal//
    static class CustomerPortal extends JDialog {
        private final Customer cust;
        private final DefaultListModel<String> listModel = new DefaultListModel<>();
        private final JLabel status = new JLabel("",SwingConstants.CENTER);
        private final JLabel tipLabel = new JLabel("",SwingConstants.CENTER);
        private int tipIdx = 0;

        private final String[] tips = {
            "Never share OTPs or PINs with anyone.",
            "Use strong passwords & change them regularly.",
            "Verify URLs before entering card details.",
            "Enable SMS/Email alerts for every transaction."
        };
        
        private static final String FREEZE_MSG = "Kindly contact bank for more details!";
        private static final int[] PIE_COLORS = {0x4CAF50,0xFFC107,0x2196F3,0x9C27B0};
        private static final String[] PIE_LABELS = {"Deposit","Withdrawal","Purchase","Transfer"};

        CustomerPortal(Customer c) {
            super((Frame)null,"Customer Portal – "+c.name,false);
            cust = c;
            setUndecorated(true);
            setSize(400,480);
            setLocationRelativeTo(null);
            setLayout(null);

            JPanel card = new JPanel(null);
            card.setBounds(10,10,380,460);
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createLineBorder(new Color(0,120,215),2));
            add(card);

            JLabel head = new JLabel("Customer Portal",SwingConstants.CENTER);
            head.setFont(head.getFont().deriveFont(Font.BOLD,18f));
            head.setBounds(0,12,380,24); 
            card.add(head);

            PiePanel pie = new PiePanel();
            pie.setBounds(30,50,320,180); 
            card.add(pie);

            int lx=30;
            for(int i=0;i<PIE_LABELS.length;i++){
                JLabel box=new JLabel(); 
                box.setOpaque(true);
                box.setBackground(new Color(PIE_COLORS[i]));
                box.setBounds(lx,235,15,15); 
                card.add(box);

                JLabel lbl=new JLabel(PIE_LABELS[i]);
                lbl.setFont(lbl.getFont().deriveFont(11f));
                lbl.setBounds(lx+20,233,75,18); 
                card.add(lbl);
                lx+=85;
            }

            JList<String> list = new JList<>(listModel);
            JScrollPane sp = new JScrollPane(list);
            sp.setBounds(30,260,320,90); 
            card.add(sp);

            boolean hasWarn = WARNINGS.containsKey(cust.id);
            if (hasWarn) {
                JLabel warn=new JLabel("⚠ "+WARNINGS.get(cust.id),SwingConstants.CENTER);
                warn.setForeground(Color.RED);
                warn.setFont(warn.getFont().deriveFont(Font.BOLD,13f));
                warn.setBounds(30,355,320,20); 
                card.add(warn);
                tipLabel.setBounds(30,380,320,20);
                status.setBounds(30,405,320,24);
            } else {
                tipLabel.setBounds(30,355,320,20);
                status.setBounds(30,380,320,24);
            }

            tipLabel.setFont(tipLabel.getFont().deriveFont(Font.ITALIC,12f));
            card.add(tipLabel);
            status.setFont(status.getFont().deriveFont(Font.BOLD,14f));
            card.add(status);

            refresh();
            new javax.swing.Timer(1000, e -> { refresh(); pie.repaint(); }).start();
            new javax.swing.Timer(3000, e -> rotateTip()).start();

            setOpacity(0f); 
            setVisible(true);
            new javax.swing.Timer(15,new AbstractAction() {
                float a=0f;
                public void actionPerformed(ActionEvent e){
                    a+=0.05f;
                    if(a>=1){ 
                        setOpacity(1f); 
                        ((javax.swing.Timer)e.getSource()).stop(); 
                    }
                    else setOpacity(a);
                }}).start();
        }

        class PiePanel extends JPanel {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Map<TxType,Integer> cnt = new EnumMap<>(TxType.class);
                for(TxType t:TxType.values()) cnt.put(t,0);
                TRANSACTIONS.stream()
                    .filter(tx->tx.custId==cust.id)
                    .forEach(tx->cnt.put(tx.type,cnt.get(tx.type)+1));
                int total = cnt.values().stream().mapToInt(i->i).sum();
                if (total==0) return;
                int r=Math.min(getWidth(),getHeight())-10;
                int x=(getWidth()-r)/2, y=(getHeight()-r)/2, start=0, idx=0;
                Graphics2D g2=(Graphics2D)g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                  RenderingHints.VALUE_ANTIALIAS_ON);
                for(TxType t:TxType.values()){
                    int v=cnt.get(t); 
                    if(v==0){idx++;continue;}
                    int arc=(int)Math.round(v*360.0/total);
                    g2.setColor(new Color(PIE_COLORS[idx++])); 
                    g2.fillArc(x,y,r,r,start,arc);
                    start+=arc;
                }
            }
        }
        
        private void refresh() {
            listModel.clear();
            TRANSACTIONS.stream()
                .filter(tx->tx.custId==cust.id)
                .sorted(Comparator.comparing((Transaction t)->t.ts).reversed())
                .limit(5)
                .forEach(tx->listModel.addElement(
                    tx.ts.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    +"  "+tx.type+"  ₹"+(int)tx.amount
                    +(tx.alert.isEmpty()?"":" ⚠")));
            
            if (cust.isFrozen) {
                status.setText("❄️ ACCOUNT FROZEN");
                status.setForeground(Color.RED);
                tipLabel.setText(FREEZE_MSG);
            } else {
                status.setText("✅ Account Active");
                status.setForeground(new Color(0,128,0));
            }
        }
        
        private void rotateTip() {
            if (cust.isFrozen) return;
            tipLabel.setText("💡 "+tips[(tipIdx++)%tips.length]);
        }
    }

    private static Customer getCust(int id) {
        return CUSTOMERS.stream()
                .filter(c->c.id==id)
                .findFirst()
                .orElseThrow();
    }

    static class Doc implements DocumentListener {
        final Runnable r;
        Doc(Runnable r){ this.r = r; }
        public void insertUpdate(DocumentEvent e){ r.run(); }
        public void removeUpdate(DocumentEvent e){ r.run(); }
        public void changedUpdate(DocumentEvent e){ r.run(); }
    }
}