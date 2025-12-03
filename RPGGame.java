import javax.swing.*;
import java.awt.BorderLayout;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// ---------- Interfaces e classes de domínio ----------
interface Usavel {
    void usarNo(Jogador p);
    String descricao();
}

abstract class Personagem {
    protected String nome;
    protected int vidaMax;
    protected int vida;
    protected int ataque;

    public Personagem(String nome, int vidaMax, int ataque) {
        this.nome = nome;
        this.vidaMax = vidaMax;
        this.vida = vidaMax;
        this.ataque = ataque;
    }

    public boolean estaVivo() { return vida > 0; }

    public void receberDano(int d) {
        vida -= d;
        if (vida < 0) vida = 0;
    }

    public void curar(int q) {
        vida += q;
        if (vida > vidaMax) vida = vidaMax;
    }

    public String getNome() { return nome; }
    public int getVida() { return vida; }
    public int getVidaMax() { return vidaMax; }

    public abstract int atacar();
}

class Jogador extends Personagem {
    private int nivel;
    private int experiencia;
    private List<Usavel> inventario;

    public Jogador(String nome) {
        super(nome, 100, 10);
        this.nivel = 1;
        this.experiencia = 0;
        this.inventario = new ArrayList<>();
        inventario.add(new PocaoPequena());
    }

    @Override
    public int atacar() {
        return ataque + nivel - 1;
    }

    public void ganharXP(int xp) {
        experiencia += xp;
        while (experiencia >= 100) {
            experiencia -= 100;
            nivelUp();
        }
    }

    private void nivelUp() {
        nivel++;
        vidaMax += 15;
        ataque += 2;
        vida = vidaMax;
    }

    public int getNivel() { return nivel; }
    public int getExperiencia() { return experiencia; }

    public List<Usavel> getInventario() { return inventario; }
    public void addItem(Usavel item) { inventario.add(item); }
    public Usavel removerItem(int index) { return inventario.remove(index); }
}

abstract class Inimigo extends Personagem {
    protected int recompensaXP;

    public Inimigo(String nome, int vidaMax, int ataque, int recompensaXP) {
        super(nome, vidaMax, ataque);
        this.recompensaXP = recompensaXP;
    }

    public int getRecompensaXP() { return recompensaXP; }
}

class Lobo extends Inimigo {
    public Lobo() { super("Lobo", 30, 6, 30); }
    @Override
    public int atacar() {
        if (Math.random() < 0.15) return ataque * 2;
        return ataque;
    }
}

class Goblin extends Inimigo {
    public Goblin() { super("Goblin", 25, 5, 25); }
    @Override
    public int atacar() {
        if (Math.random() < 0.12) return ataque + 3;
        return ataque;
    }
}

class Troll extends Inimigo {
    public Troll() { super("Troll", 50, 8, 50); }
    @Override
    public int atacar() {
        if (Math.random() < 0.10) return ataque + 6;
        return ataque;
    }
}

// ---------- Itens ----------
class PocaoPequena implements Usavel {
    public void usarNo(Jogador p) { p.curar(25); }
    public String descricao() { return "Poção Pequena (+25 vida)"; }
}

class PocaoMedia implements Usavel {
    public void usarNo(Jogador p) { p.curar(50); }
    public String descricao() { return "Poção Média (+50 vida)"; }
}

// ---------- Salvamento ----------
class SaveManager {
    private static final String SAVE_FILE = "save.txt";

    public static void salvar(Jogador j) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(SAVE_FILE))) {
            pw.println(j.getNome());
            pw.println(j.getVida());
            pw.println(j.getVidaMax());
            pw.println(j.getNivel());
            pw.println(j.getExperiencia());
            for (Usavel it : j.getInventario()) pw.println(it.descricao());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static Jogador carregar() {
        File f = new File(SAVE_FILE);
        if (!f.exists()) return null;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String nome = br.readLine();
            int vida = Integer.parseInt(br.readLine());
            int vidaMax = Integer.parseInt(br.readLine());
            int nivel = Integer.parseInt(br.readLine());
            int xp = Integer.parseInt(br.readLine());

            Jogador j = new Jogador(nome);
            j.vidaMax = vidaMax;
            j.vida = vida;

            while (j.getNivel() < nivel) j.ganharXP(100);
            while (j.getExperiencia() < xp) j.ganharXP(1);

            String line;
            j.getInventario().clear();
            while ((line = br.readLine()) != null) {
                if (line.contains("Pequena")) j.addItem(new PocaoPequena());
                else if (line.contains("Média")) j.addItem(new PocaoMedia());
            }
            return j;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

// ---------- Sistema de jogo e GUI ----------
public class RPGGame {
    private Jogador jogador;
    private Inimigo inimigoAtual;
    private Random rnd = new Random();

    private JFrame frame;
    private JTextArea logArea;
    private JLabel lblJogador, lblInimigo, lblStats;
    private JButton btnBatalhar, btnCurar, btnProcurar, btnSalvar, btnCarregar, btnUsarItem;
    private JComboBox<String> inventarioBox;

    public RPGGame() {
        this.jogador = new Jogador("Herói");
        criarGUI();
        atualizarGUI();
    }

    private void criarGUI() {
        frame = new JFrame("Aventura na Floresta Sombria - Mini RPG");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(700, 500);
        frame.setLocationRelativeTo(null);

        JPanel topo = new JPanel(new BorderLayout());
        lblJogador = new JLabel();
        lblInimigo = new JLabel();
        topo.add(lblJogador, BorderLayout.WEST);
        topo.add(lblInimigo, BorderLayout.EAST);

        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(logArea);

        JPanel botoes = new JPanel();
        btnProcurar = new JButton("Procurar Inimigo");
        btnBatalhar = new JButton("Atacar");
        btnCurar = new JButton("Descansar (curar 15)");
        btnSalvar = new JButton("Salvar");
        btnCarregar = new JButton("Carregar");
        btnUsarItem = new JButton("Usar Item");

        inventarioBox = new JComboBox<>();

        botoes.add(btnProcurar);
        botoes.add(btnBatalhar);
        botoes.add(btnCurar);
        botoes.add(inventarioBox);
        botoes.add(btnUsarItem);
        botoes.add(btnSalvar);
        botoes.add(btnCarregar);

        lblStats = new JLabel();

        frame.getContentPane().add(topo, BorderLayout.NORTH);
        frame.getContentPane().add(scroll, BorderLayout.CENTER);
        frame.getContentPane().add(botoes, BorderLayout.SOUTH);
        frame.getContentPane().add(lblStats, BorderLayout.WEST);

        btnProcurar.addActionListener(e -> procurarInimigo());
        btnBatalhar.addActionListener(e -> batalhaTurno());
        btnCurar.addActionListener(e -> descansar());
        btnSalvar.addActionListener(e -> { SaveManager.salvar(jogador); log("Jogo salvo."); });
        btnCarregar.addActionListener(e -> { Jogador c = SaveManager.carregar(); if (c != null) { jogador = c; log("Jogo carregado."); atualizarGUI(); } else log("Nenhum save encontrado."); });
        btnUsarItem.addActionListener(e -> usarItemSelecionado());

        frame.setVisible(true);
    }

    private void procurarInimigo() {
        int x = rnd.nextInt(3);
        switch (x) {
            case 0: inimigoAtual = new Lobo(); break;
            case 1: inimigoAtual = new Goblin(); break;
            default: inimigoAtual = new Troll(); break;
        }
        log("Um " + inimigoAtual.getNome() + " aparece!");
        atualizarGUI();
    }

    private void batalhaTurno() {
        if (inimigoAtual == null || !inimigoAtual.estaVivo()) {
            log("Não há inimigo para atacar.");
            return;
        }

        int dano = jogador.atacar();
        inimigoAtual.receberDano(dano);
        log(jogador.getNome() + " causou " + dano + " de dano ao " + inimigoAtual.getNome());

        if (!inimigoAtual.estaVivo()) {
            log(inimigoAtual.getNome() + " foi derrotado!");
            jogador.ganharXP(inimigoAtual.getRecompensaXP());
            if (rnd.nextDouble() < 0.25) {
                jogador.addItem(new PocaoMedia());
                log("O inimigo deixou uma Poção Média!");
            }
            inimigoAtual = null;
            atualizarGUI();
            return;
        }

        int danoInimigo = inimigoAtual.atacar();
        jogador.receberDano(danoInimigo);
        log(inimigoAtual.getNome() + " causou " + danoInimigo + " de dano ao jogador.");

        if (!jogador.estaVivo()) {
            log("Você foi derrotado e revive com metade da vida.");
            jogador.curar(jogador.getVidaMax() / 2);
            jogador.vida = jogador.getVidaMax() / 2;
        }

        atualizarGUI();
    }

    private void descansar() {
        jogador.curar(15);
        log("Você recuperou 15 de vida.");

        if (inimigoAtual != null && inimigoAtual.estaVivo()) {
            int dano = inimigoAtual.atacar();
            jogador.receberDano(dano);
            log(inimigoAtual.getNome() + " atacou enquanto você descansava!");
        }
        atualizarGUI();
    }

    private void usarItemSelecionado() {
        int idx = inventarioBox.getSelectedIndex();
        if (idx < 0 || idx >= jogador.getInventario().size()) {
            log("Selecione um item válido.");
            return;
        }
        Usavel it = jogador.removerItem(idx);
        it.usarNo(jogador);
        log("Você usou: " + it.descricao());
        atualizarGUI();
    }

    private void atualizarGUI() {
        lblJogador.setText("Jogador: " + jogador.getNome() + "  Vida: " +
                jogador.getVida() + "/" + jogador.getVidaMax() +
                "  Nível: " + jogador.getNivel() +
                " XP: " + jogador.getExperiencia());

        if (inimigoAtual != null)
            lblInimigo.setText("Inimigo: " + inimigoAtual.getNome() + "  Vida: " +
                    inimigoAtual.getVida() + "/" + inimigoAtual.getVidaMax());
        else
            lblInimigo.setText("Inimigo: nenhum");

        inventarioBox.removeAllItems();
        for (Usavel it : jogador.getInventario()) inventarioBox.addItem(it.descricao());

        lblStats.setText("Vida: " + jogador.getVida() +
                ", Ataque: " + jogador.ataque +
                ", Inventário: " + jogador.getInventario().size());
    }

    private void log(String s) {
        logArea.append(s + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RPGGame());
    }
}
