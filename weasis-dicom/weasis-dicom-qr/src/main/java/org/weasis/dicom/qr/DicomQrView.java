/*
 * Copyright (c) 2009-2020 Weasis Team and other contributors.
 *
 * This program and the accompanying materials are made available under the terms of the Eclipse
 * Public License 2.0 which is available at https://www.eclipse.org/legal/epl-2.0, or the Apache
 * License, Version 2.0 which is available at https://www.apache.org/licenses/LICENSE-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0 OR Apache-2.0
 */
package org.weasis.dicom.qr;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Locale.Category;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListDataEvent;
import javax.swing.table.AbstractTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Level;
import org.dcm4che3.data.Tag;
import org.dcm4che3.img.util.DicomObjectUtil;
import org.dcm4che3.net.QueryOption;
import org.dcm4che3.net.Status;
import org.dcm4che3.net.service.QueryRetrieveLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.weasis.core.api.explorer.DataExplorerView;
import org.weasis.core.api.gui.util.AbstractItemDialogPage;
import org.weasis.core.api.gui.util.AppProperties;
import org.weasis.core.api.gui.util.CheckBoxModel;
import org.weasis.core.api.gui.util.DropDownButton;
import org.weasis.core.api.gui.util.GroupCheckBoxMenu;
import org.weasis.core.api.gui.util.GroupRadioMenu;
import org.weasis.core.api.gui.util.GuiExecutor;
import org.weasis.core.api.gui.util.GuiUtils;
import org.weasis.core.api.gui.util.WinUtil;
import org.weasis.core.api.media.data.MediaSeriesGroup;
import org.weasis.core.api.media.data.MediaSeriesGroupNode;
import org.weasis.core.api.media.data.Series;
import org.weasis.core.api.media.data.TagUtil;
import org.weasis.core.api.media.data.TagW;
import org.weasis.core.api.media.data.TagW.TagType;
import org.weasis.core.api.net.auth.AuthMethod;
import org.weasis.core.api.net.auth.OAuth2ServiceFactory;
import org.weasis.core.api.service.WProperties;
import org.weasis.core.api.util.Bundles;
import org.weasis.core.api.util.ResourceUtil;
import org.weasis.core.api.util.ResourceUtil.ActionIcon;
import org.weasis.core.api.util.ThreadUtil;
import org.weasis.core.ui.pref.PreferenceDialog;
import org.weasis.core.ui.tp.raven.datetime.DatePicker;
import org.weasis.core.ui.tp.raven.datetime.event.DateSelectionListener;
import org.weasis.core.ui.tp.raven.spinner.SpinnerProgress;
import org.weasis.core.util.FileUtil;
import org.weasis.core.util.StringUtil;
import org.weasis.dicom.codec.DicomSeries;
import org.weasis.dicom.codec.TagD;
import org.weasis.dicom.codec.display.CharsetEncoding;
import org.weasis.dicom.codec.display.Modality;
import org.weasis.dicom.explorer.DicomModel;
import org.weasis.dicom.explorer.LoadLocalDicom;
import org.weasis.dicom.explorer.PluginOpeningStrategy;
import org.weasis.dicom.explorer.imp.ImportDicom;
import org.weasis.dicom.explorer.main.DicomExplorer;
import org.weasis.dicom.explorer.pref.node.AbstractDicomNode;
import org.weasis.dicom.explorer.pref.node.AbstractDicomNode.RetrieveType;
import org.weasis.dicom.explorer.pref.node.AbstractDicomNode.UsageType;
import org.weasis.dicom.explorer.pref.node.AuthenticationPersistence;
import org.weasis.dicom.explorer.pref.node.DefaultDicomNode;
import org.weasis.dicom.explorer.pref.node.DicomWebNode;
import org.weasis.dicom.explorer.pref.node.DicomWebNode.WebType;
import org.weasis.dicom.explorer.rs.RsQueryParams;
import org.weasis.dicom.explorer.rs.RsQueryResult;
import org.weasis.dicom.explorer.wado.DownloadManager;
import org.weasis.dicom.op.CFind;
import org.weasis.dicom.param.AdvancedParams;
import org.weasis.dicom.param.ConnectOptions;
import org.weasis.dicom.param.DicomParam;
import org.weasis.dicom.param.DicomProgress;
import org.weasis.dicom.param.DicomState;
import org.weasis.dicom.tool.DicomListener;
import org.weasis.dicom.web.HttpWarning;

public class DicomQrView extends AbstractItemDialogPage implements ImportDicom {

  private static final Logger LOGGER = LoggerFactory.getLogger(DicomQrView.class);

  /** Depth of a study path in the result tree: root, patient, study. */
  private static final int STUDY_LEVEL = 3;

  private static final int SERIES_LEVEL = 4;

  private DicomWebNode retrieveNode;

  public enum Period {
    ALL(Messages.getString("DicomQrView.any_date"), () -> null),

    TODAY(Messages.getString("DicomQrView.today"), Period::today),

    YESTERDAY(Messages.getString("DicomQrView.yesterday"), () -> today().minusDays(1)),

    BEFORE_YESTERDAY(Messages.getString("DicomQrView.day_before_yest"), () -> today().minusDays(2)),

    CUR_WEEK(
        Messages.getString("DicomQrView.this_week"),
        () -> today().with(WeekFields.of(Locale.getDefault(Category.FORMAT)).dayOfWeek(), 1),
        Period::today),

    CUR_MONTH(
        Messages.getString("DicomQrView.this_month"),
        () -> today().with(TemporalAdjusters.firstDayOfMonth()),
        Period::today),

    CUR_YEAR(
        Messages.getString("DicomQrView.this_year"),
        () -> today().with(TemporalAdjusters.firstDayOfYear()),
        Period::today),

    LAST_DAY(Messages.getString("DicomQrView.last_24h"), () -> today().minusDays(1), Period::today),

    LAST_2_DAYS(
        Messages.getString("DicomQrView.last_2_d"), () -> today().minusDays(2), Period::today),

    LAST_3_DAYS(
        Messages.getString("DicomQrView.last_3_d"), () -> today().minusDays(3), Period::today),

    LAST_WEEK(Messages.getString("DicomQrView.last_w"), () -> today().minusWeeks(1), Period::today),

    LAST_2_WEEKS(
        Messages.getString("DicomQrView.last_2_w"), () -> today().minusWeeks(2), Period::today),

    LAST_MONTH(
        Messages.getString("DicomQrView.last_m"), () -> today().minusMonths(1), Period::today),

    LAST_3_MONTHS(
        Messages.getString("DicomQrView.last_3_m"), () -> today().minusMonths(3), Period::today),

    LAST_6_MONTHS(
        Messages.getString("DicomQrView.last_6_m"), () -> today().minusMonths(6), Period::today),

    LAST_YEAR(
        Messages.getString("DicomQrView.last_year"), () -> today().minusYears(1), Period::today),

    CUSTOM(Messages.getString("DicomQrView.custom_date_range"), () -> null);

    private final String displayName;
    private final Supplier<LocalDate> startSupplier;
    private final Supplier<LocalDate> endSupplier;

    Period(String name, Supplier<LocalDate> dateSupplier) {
      this.displayName = name;
      this.startSupplier = dateSupplier;
      this.endSupplier = dateSupplier;
    }

    Period(String name, Supplier<LocalDate> startSupplier, Supplier<LocalDate> endSupplier) {
      this.displayName = name;
      this.startSupplier = startSupplier;
      this.endSupplier = endSupplier;
    }

    public LocalDate getStart() {
      return startSupplier.get();
    }

    public LocalDate getEnd() {
      return endSupplier.get();
    }

    private static LocalDate today() {
      return LocalDate.now(ZoneId.systemDefault());
    }

    @Override
    public String toString() {
      return displayName;
    }

    public static Period getPeriod(String name) {
      if (StringUtil.hasText(name)) {
        try {
          return Period.valueOf(name);
        } catch (Exception e) {
          LOGGER.error("Cannot get Period from {}", name, e);
        }
      }
      return null;
    }
  }

  private static final String LAST_SEL_NODE = "lastSelNode";
  private static final String LAST_CALLING_NODE = "lastCallingNode";
  private static final String LAST_DICOM_CHARSET = "lastRDicomCharset";
  private static final String LAST_RETRIEVE_TYPE = "lastRetrieveType";
  private static final String LAST_RETRIEVE_LIMIT = "lastRetrieveLimit";
  private static final String LAST_SEL_TEMPLATE = "lastSelTemplate";
  private static final String PATIENT_FILTERS_EXPANDED = "patientFiltersExpanded";
  private static final int PATIENT_BUTTON_MAX_WIDTH = 220;
  private final JComboBox<AbstractDicomNode> comboDestinationNode = new JComboBox<>();
  private final JComboBox<SearchParameters> templateComboBox = new JComboBox<>();
  private final JTextField tfSearch = new JTextField();
  private final JToggleButton fuzzyButton =
      new JToggleButton(ResourceUtil.getIcon(ActionIcon.FUZZY));
  private final JLabel searchWarning = new JLabel();
  private final RetrieveTree tree = new RetrieveTree();
  private final StudyTableModel studyTableModel = new StudyTableModel();
  private final SeriesTableModel seriesTableModel = new SeriesTableModel();
  private final JTable studyTable = new JTable(studyTableModel);
  private final JTable seriesTable = new JTable(seriesTableModel);
  private MediaSeriesGroup selectedTableStudy;
  private final JButton sourceSettingsButton =
      new JButton(Messages.getString("DicomQrView.settings"));

  private final JComboBox<TagW> comboTags =
      new JComboBox<>(
          TagD.getTagFromIDs(
              Tag.PatientName,
              Tag.PatientID,
              Tag.AccessionNumber,
              Tag.StudyID,
              Tag.StudyDescription,
              Tag.StudyInstanceUID,
              Tag.ReferringPhysicianName,
              Tag.PerformingPhysicianName,
              Tag.NameOfPhysiciansReadingStudy));
  private final GroupCheckBoxMenu groupMod = new GroupCheckBoxMenu();
  private final DropDownButton modButton =
      new DropDownButton(
          "search_mod", // NON-NLS
          Messages.getString("DicomQrView.modalities"),
          GuiUtils.getDownArrowIcon(),
          groupMod) {
        @Override
        protected JPopupMenu getPopupMenu() {
          JPopupMenu menu =
              (getMenuModel() == null) ? new JPopupMenu() : getMenuModel().createJPopupMenu();
          menu.setInvoker(this);
          return menu;
        }
      };
  private Period currentPeriod;
  private final GroupRadioMenu<Period> groupDate =
      new GroupRadioMenu<>() {
        @Override
        public void contentsChanged(ListDataEvent e) {
          super.contentsChanged(e);
          currentPeriod = getSelectedItem();
          boolean custom = currentPeriod == Period.CUSTOM;
          startDatePicker.getEditor().setEnabled(custom);
          endDatePicker.getEditor().setEnabled(custom);
          if (currentPeriod != null && !custom) {
            startDatePicker.removeDateSelectionListener(dateChangeListener);
            endDatePicker.removeDateSelectionListener(dateChangeListener);
            startDatePicker.setSelectedDate(currentPeriod.getStart());
            endDatePicker.setSelectedDate(currentPeriod.getEnd());
            startDatePicker.addDateSelectionListener(dateChangeListener);
            endDatePicker.addDateSelectionListener(dateChangeListener);
          }
        }
      };
  private final DropDownButton dateButton =
      new DropDownButton(
          "search_date", // NON-NLS
          Messages.getString("DicomQrView.dates"),
          GuiUtils.getDownArrowIcon(),
          groupDate) {
        @Override
        protected JPopupMenu getPopupMenu() {
          JPopupMenu menu =
              (getMenuModel() == null) ? new JPopupMenu() : getMenuModel().createJPopupMenu();
          menu.setInvoker(this);
          return menu;
        }
      };
  private final DateSelectionListener dateChangeListener =
      a -> {
        if (currentPeriod != Period.CUSTOM) {
          groupDate.setSelected(Period.CUSTOM);
        }
      };
  private final ActionListener destNodeListener = evt -> applySelectedArchive();
  private final ChangeListener queryListener = e -> dicomQuery();
  private final DatePicker startDatePicker = buildStudyDatePicker();
  private final DatePicker endDatePicker = buildStudyDatePicker();
  private final DatePicker birthDatePicker = buildDatePicker();
  // Patient filters: a row under the text search, folded behind a button showing their values
  // "Any" first, then the TagD.Sex values
  private final JComboBox<Object> comboSex =
      new JComboBox<>(
          Stream.concat(
                  Stream.of(Messages.getString("DicomQrView.sex_any")),
                  Stream.of(TagD.Sex.values()))
              .toArray());
  private final JButton patientButton = new JButton();
  private JPanel patientPanel;
  private final JComboBox<RetrieveType> comboDicomRetrieveType =
      new JComboBox<>(RetrieveType.values());
  private final JComboBox<AbstractDicomNode> comboCallingNode = new JComboBox<>();
  private final JComboBox<CharsetEncoding> comboCharset = new JComboBox<>(CharsetEncoding.values());
  private final DicomListener dicomListener;
  private final ExecutorService executor = ThreadUtil.newFixedThreadPool(3, "DicomQueryRetrieve");
  private final ExecutorService queryExecutor =
      ThreadUtil.newCachedThreadPool("DicomMultiPacsQuery");
  private final AtomicInteger searchGeneration = new AtomicInteger();
  private final List<Future<?>> queryFutures = Collections.synchronizedList(new ArrayList<>());
  private Map<String, QuerySource> studySources = new HashMap<>();
  private final JSpinner limitSpinner = new JSpinner();
  private final JSpinner pageSpinner = new JSpinner();
  private QueryProcess process;
  private AuthMethod authMethod;
  private final SpinnerProgress progressBar = new SpinnerProgress();
  final JLabel lblCalling =
      new JLabel(Bundles.field(Messages.getString("DicomQrView.calling_node")));
  private final JLabel lblCharset = new JLabel(Bundles.field(Messages.getString("charset")));
  private final JLabel lblRetrieve =
      new JLabel(Bundles.field(Messages.getString("DicomQrView.retrieve")));

  public DicomQrView() {
    super(Messages.getString("DicomQrView.title"));
    GuiUtils.setNumberModel(limitSpinner, 0, 0, 999, 5);
    GuiUtils.setNumberModel(pageSpinner, 1, 1, 99999, 1);
    SearchParameters.loadSearchParameters(templateComboBox);
    initGUI();
    initialize(true);

    DicomListener dcmListener = null;
    try {
      PluginOpeningStrategy openingStrategy =
          new PluginOpeningStrategy(DownloadManager.getOpeningViewer());
      openingStrategy.setFullImportSession(false);
      DataExplorerView dicomView = GuiUtils.getUICore().getExplorerPlugin(DicomExplorer.NAME);
      if (dicomView != null && dicomView.getDataExplorerModel() instanceof DicomModel model) {
        DicomProgress progress = new DicomProgress();
        progress.addProgressListener(
            p -> {
              Path current = p.getProcessedFile();
              if (current != null && p.getAttributes() == null) {
                // The series this object belongs to is resolved from the object itself: a C-MOVE
                // sends it here instead of through the retrieve association
                LoadQrSeries.applyIdentityOverrides(current, model, null);
                LoadLocalDicom task =
                    new LoadLocalDicom(
                        new File[] {current.toFile()}, false, model, openingStrategy);
                DicomModel.LOADING_EXECUTOR.execute(task);
              }
            });
        dcmListener = new DicomListener(getSessionTempFolder(), progress);
      } else {
        dcmListener = new DicomListener(getSessionTempFolder());
      }

    } catch (RuntimeException e) {
      LOGGER.error("Cannot start DICOM listener", e);
    }
    dicomListener = dcmListener;
  }

  public static WProperties getPersistence() {
    return GuiUtils.getUICore().getPluginPersistence(DicomQrView.class.getPackageName());
  }

  public static Path getSessionTempFolder() {
    return FileUtil.createTempDir(
        AppProperties.buildAccessibleTempDirectory("tmp", "qr")); // NON-NLS;
  }

  public void initGUI() {
    tree.setSeriesLoader(this::loadSeriesInTree);
    setLayout(
        new BorderLayout(
            GuiUtils.getScaleLength(ITEM_SEPARATOR), GuiUtils.getScaleLength(ITEM_SEPARATOR)));
    JPanel top = new JPanel(new BorderLayout());
    JPanel heading = new JPanel(new BorderLayout());
    sourceSettingsButton.addActionListener(_ -> showSourceSettings());
    heading.add(new JLabel(Messages.getString("DicomQrView.pacs_search")), BorderLayout.WEST);
    heading.add(
        new JLabel(Messages.getString("DicomQrView.parallel_search_hint")), BorderLayout.CENTER);
    heading.add(sourceSettingsButton, BorderLayout.EAST);
    top.add(heading, BorderLayout.NORTH);
    top.add(getSearchPanel(), BorderLayout.CENTER);
    top.add(getCtrlSearchPanel(), BorderLayout.SOUTH);

    studyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    studyTable.setAutoCreateRowSorter(true);
    studyTable.setFillsViewportHeight(true);
    seriesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    seriesTable.setFillsViewportHeight(true);
    studyTable
        .getSelectionModel()
        .addListSelectionListener(
            e -> {
              if (!e.getValueIsAdjusting()) {
                displaySelectedStudySeries();
              }
            });
    studyTable.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent e) {
            int viewRow = studyTable.rowAtPoint(e.getPoint());
            int viewColumn = studyTable.columnAtPoint(e.getPoint());
            if (e.getClickCount() == 2 && viewRow >= 0 && viewColumn == 1) {
              importPatientAndClose(
                  studyTableModel.getStudy(studyTable.convertRowIndexToModel(viewRow)));
            }
          }
        });
    seriesTable.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2) {
              openSelectedSeries();
            }
          }
        });
    JScrollPane studyScroll = new JScrollPane(studyTable);
    JScrollPane seriesScroll = new JScrollPane(seriesTable);
    JSplitPane results = new JSplitPane(JSplitPane.VERTICAL_SPLIT, studyScroll, seriesScroll);
    results.setResizeWeight(0.62);
    results.setContinuousLayout(true);
    results.setOneTouchExpandable(true);
    JPanel seriesPanel = new JPanel(new BorderLayout());
    seriesPanel.add(
        new JLabel(Messages.getString("DicomQrView.series_of_study")), BorderLayout.NORTH);
    seriesPanel.add(results, BorderLayout.CENTER);
    JPanel content =
        new JPanel(
            new BorderLayout(
                GuiUtils.getScaleLength(ITEM_SEPARATOR), GuiUtils.getScaleLength(ITEM_SEPARATOR)));
    content.add(top, BorderLayout.NORTH);
    content.add(seriesPanel, BorderLayout.CENTER);
    add(content, BorderLayout.CENTER);
    setBorder(GuiUtils.getEmptyBorder(ITEM_SEPARATOR));
  }

  private void showSourceSettings() {
    JDialog dialog =
        new JDialog(
            SwingUtilities.getWindowAncestor(this),
            Messages.getString("dicom.source"),
            java.awt.Dialog.ModalityType.APPLICATION_MODAL);
    JPanel settings =
        GuiUtils.getVerticalBoxLayoutPanel(
            getArchivePanel(), getCallingNodePanel(), getCharsetPanel());
    JButton done = new JButton(Messages.getString("close"));
    done.addActionListener(_ -> dialog.dispose());
    JPanel body = new JPanel(new BorderLayout());
    body.add(settings, BorderLayout.CENTER);
    body.add(done, BorderLayout.SOUTH);
    dialog.setContentPane(body);
    dialog.pack();
    dialog.setLocationRelativeTo(this);
    dialog.setVisible(true);
  }

  public JPanel getArchivePanel() {
    JLabel lblDest = new JLabel(Bundles.field(Messages.getString("DicomQrView.arc")));
    AbstractDicomNode.addTooltipToComboList(comboDestinationNode);
    GuiUtils.setPreferredWidth(comboDestinationNode, 250, 150);

    comboDicomRetrieveType.setToolTipText(Messages.getString("DicomQrView.msg_sel_type"));
    return GuiUtils.getFlowLayoutPanel(
        ITEM_SEPARATOR_SMALL,
        ITEM_SEPARATOR,
        lblDest,
        comboDestinationNode,
        GuiUtils.boxHorizontalStrut(BLOCK_SEPARATOR),
        lblRetrieve,
        comboDicomRetrieveType);
  }

  public JPanel getCallingNodePanel() {
    GuiUtils.setPreferredWidth(comboCallingNode, 230, 150);
    AbstractDicomNode.addTooltipToComboList(comboCallingNode);

    final JButton btnGeneralOptions = new JButton(Messages.getString("DicomQrView.more_opt"));
    btnGeneralOptions.addActionListener(
        _ -> {
          applyChange();
          PreferenceDialog dialog = new PreferenceDialog(SwingUtilities.getWindowAncestor(this));
          dialog.showPage(
              org.weasis.dicom.explorer.Messages.getString("DicomNodeListView.node_list"));
          GuiUtils.showCenterScreen(dialog);
          initNodeList();
        });
    return GuiUtils.getFlowLayoutPanel(
        ITEM_SEPARATOR_SMALL,
        ITEM_SEPARATOR,
        lblCalling,
        comboCallingNode,
        GuiUtils.boxHorizontalStrut(BLOCK_SEPARATOR),
        btnGeneralOptions);
  }

  public JPanel getCharsetPanel() {
    GuiUtils.setPreferredWidth(comboCharset, 350, 200);
    return GuiUtils.getFlowLayoutPanel(
        ITEM_SEPARATOR_SMALL, ITEM_SEPARATOR, lblCharset, comboCharset);
  }

  public JPanel getCtrlSearchPanel() {
    progressBar.setEnabled(false);
    JButton searchBtn = new JButton(Messages.getString("DicomQrView.search"));
    searchBtn.setToolTipText(Messages.getString("DicomQrView.tips_dcm_query"));
    searchBtn.addActionListener(e -> dicomQuery());
    return GuiUtils.getFlowLayoutPanel(
        FlowLayout.TRAILING,
        ITEM_SEPARATOR_SMALL,
        ITEM_SEPARATOR,
        progressBar,
        GuiUtils.boxHorizontalStrut(BLOCK_SEPARATOR),
        searchWarning,
        GuiUtils.boxHorizontalStrut(BLOCK_SEPARATOR),
        searchBtn);
  }

  public JPanel getSearchPanel() {
    List<Object> list = Stream.of(Modality.values()).collect(Collectors.toList());
    list.set(0, Messages.getString("DicomQrView.all_mod"));
    groupMod.setModel(list, true, true);
    modButton.setToolTipText(Messages.getString("DicomQrView.select_mod"));

    Period[] listDate = {
      Period.TODAY,
      Period.YESTERDAY,
      Period.LAST_WEEK,
      Period.LAST_2_WEEKS,
      Period.LAST_MONTH,
      Period.LAST_YEAR,
      Period.ALL,
      Period.CUSTOM
    };
    ComboBoxModel<Period> dataModel = new DefaultComboBoxModel<>(listDate);
    groupDate.setModel(dataModel);
    groupDate.setSelected(Period.ALL);

    JLabel labelFrom = new JLabel(Messages.getString("DicomQrView.from"));
    JLabel labelTo = new JLabel(Messages.getString("DicomQrView.to"));

    JPanel modalityAndDatePanel =
        GuiUtils.getFlowLayoutPanel(
            ITEM_SEPARATOR_SMALL,
            ITEM_SEPARATOR,
            modButton,
            GuiUtils.boxXLastElement(BLOCK_SEPARATOR),
            dateButton,
            GuiUtils.boxXLastElement(ITEM_SEPARATOR_LARGE),
            labelFrom,
            startDatePicker.getEditor(),
            GuiUtils.boxXLastElement(ITEM_SEPARATOR),
            labelTo,
            endDatePicker.getEditor());

    comboTags.setMaximumRowCount(15);
    // Narrower than its longest item: the popup list widens to fit the items, the tooltip has the
    // full name of the selected one
    GuiUtils.setPreferredWidth(comboTags, 170, 120);

    String buf =
        """
        <html>
          %s<br>
          &nbsp&nbsp&nbsp%s<br>
          &nbsp&nbsp&nbsp%s
        </html>
        """
            .formatted(
                Messages.getString("DicomQrView.tips_wildcard"),
                Messages.getString("DicomQrView.tips_star"),
                Messages.getString("DicomQrView.tips_question"));
    tfSearch.setToolTipText(buf);
    tfSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
    fuzzyButton.setToolTipText(Messages.getString("DicomQrView.fuzzy_tip"));
    fuzzyButton.setFocusable(false);
    fuzzyButton.putClientProperty(
        FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
    // Fuzzy matching sits inside the field, as a toggle of how the value is matched
    tfSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, fuzzyButton);
    comboTags.addItemListener(_ -> updateFuzzyOption());
    updateFuzzyOption();
    patientPanel = buildPatientPanel();
    patientButton.setIcon(GuiUtils.getDownArrowIcon());
    patientButton.addActionListener(_ -> setPatientPanelExpanded(!patientPanel.isVisible()));
    setPatientPanelExpanded(
        Boolean.parseBoolean(getPersistence().getProperty(PATIENT_FILTERS_EXPANDED)));
    JPanel textSearchPanel = buildTextSearchPanel();

    JButton clearBtn = new JButton(Messages.getString("DicomQrView.clear"));
    clearBtn.setToolTipText(Messages.getString("DicomQrView.clear_search"));
    clearBtn.addActionListener(
        e -> {
          if (templateComboBox.getSelectedIndex() == 0) {
            clearItems();
          } else {
            templateComboBox.setSelectedIndex(0);
          }
        });

    JButton addButton = new JButton(Messages.getString("save"));
    JButton deleteButton = new JButton(Messages.getString("delete"));
    deleteButton.setToolTipText(Messages.getString("delete.the.selected.item"));
    deleteButton.addActionListener(
        evt -> {
          int response =
              JOptionPane.showConfirmDialog(
                  deleteButton,
                  Bundles.format(
                      org.weasis.dicom.explorer.Messages.getString("AbstractDicomNode.delete_msg"),
                      templateComboBox.getSelectedItem()),
                  null,
                  JOptionPane.YES_NO_OPTION,
                  JOptionPane.WARNING_MESSAGE);

          if (response == 0) {
            int index = templateComboBox.getSelectedIndex();
            if (index > 1) {
              templateComboBox.removeItemAt(index);
            }
          }
        });
    addButton.addActionListener(
        evt -> {
          String message = Messages.getString("enter.a.name");
          String title = Messages.getString("search.template");

          String description =
              (String)
                  JOptionPane.showInputDialog(
                      addButton, message, title, JOptionPane.INFORMATION_MESSAGE, null, null, null);

          // description==null means the user canceled the input
          if (StringUtil.hasText(description)) {
            SearchParameters item = buildCurrentSearchParameters(description);
            templateComboBox.addItem(item);
            templateComboBox.setSelectedItem(item);
          }
        });

    templateComboBox.addItemListener(
        e -> {
          if (e.getStateChange() == ItemEvent.SELECTED) {
            applyParametersFromSelected();
          }
        });

    JPanel templatePanel =
        GuiUtils.getFlowLayoutPanel(
            ITEM_SEPARATOR_SMALL,
            ITEM_SEPARATOR,
            clearBtn,
            addButton,
            deleteButton,
            templateComboBox);
    JPanel searchPanel = GuiUtils.getVerticalBoxLayoutPanel(modalityAndDatePanel, textSearchPanel);
    searchPanel.setBorder(GuiUtils.getEmptyBorder(ITEM_SEPARATOR));
    return searchPanel;
  }

  /**
   * The text search row: the search field takes the space left and shrinks first, so that the row
   * (and the patient button showing the filter values) never needs a horizontal scroll bar.
   */
  private JPanel buildTextSearchPanel() {
    // No columns: JTextField would compute its preferred width from them and ignore this one
    GuiUtils.setPreferredWidth(tfSearch, 160, 100);
    int hGap = GuiUtils.getScaleLength(ITEM_SEPARATOR_SMALL);
    int vGap = GuiUtils.getScaleLength(ITEM_SEPARATOR);
    JPanel panel = new JPanel(new GridBagLayout());
    GridBagConstraints c = new GridBagConstraints();
    c.anchor = GridBagConstraints.LINE_START;
    c.insets = new Insets(vGap, hGap, vGap, 0);
    panel.add(comboTags, c);
    c.weightx = 1.0;
    c.fill = GridBagConstraints.HORIZONTAL;
    panel.add(tfSearch, c);
    return panel;
  }

  /**
   * Fuzzy matching only applies to Person Name values (PS3.4 C.2.2.2.1.1). The tooltip gives the
   * full name of the selected attribute, which can be cut in the combo box.
   */
  private void updateFuzzyOption() {
    TagW tag = (TagW) comboTags.getSelectedItem();
    fuzzyButton.setEnabled(tag != null && tag.getType() == TagType.DICOM_PERSON_NAME);
    comboTags.setToolTipText(tag == null ? null : tag.toString());
  }

  private boolean isFuzzyMatching() {
    return fuzzyButton.isEnabled() && fuzzyButton.isSelected();
  }

  /** Shows a short warning next to the search button, with the full messages in the tooltip. */
  private void showSearchWarning(boolean fuzzyRejected, List<HttpWarning> warnings) {
    List<String> lines = new ArrayList<>();
    String text = null;
    if (fuzzyRejected) {
      text = Messages.getString("DicomQrView.fuzzy_literal");
      lines.add(Messages.getString("DicomQrView.fuzzy_unsupported"));
    } else if (!warnings.isEmpty()) {
      text = Messages.getString("DicomQrView.server_warning");
    }
    warnings.forEach(w -> lines.add(w.text()));
    searchWarning.setText(text);
    searchWarning.setToolTipText(
        lines.isEmpty()
            ? null
            : lines.stream()
                .map(DicomQrView::escapeHtml)
                .collect(Collectors.joining("<br>", "<html>", "</html>"))); // NON-NLS
  }

  private static String escapeHtml(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); // NON-NLS
  }

  /** Whether a warning of the origin server reports that fuzzy matching was not performed. */
  private static boolean isFuzzyRejected(List<HttpWarning> warnings) {
    return warnings.stream()
        .anyMatch(w -> w.text().toLowerCase(Locale.ROOT).contains("fuzzy")); // NON-NLS
  }

  private void applyParametersFromSelected() {
    Object selectedItem = templateComboBox.getSelectedItem();
    clearItems();
    if (selectedItem instanceof SearchParameters parameters) {
      for (DicomParam dicomParam : parameters.getParameters()) {
        if (dicomParam.getTag() == Tag.ModalitiesInStudy) {
          List<String> values =
              dicomParam.getValues() == null
                  ? Collections.emptyList()
                  : List.of(dicomParam.getValues());
          if (values.isEmpty()) {
            groupMod.getModelList().forEach(b -> b.setSelected(true));
          } else {
            for (CheckBoxModel box : groupMod.getModelList()) {
              if (box.getObject() instanceof Modality modality) {
                box.setSelected(values.contains(modality.name()));
              } else {
                box.setSelected(false);
              }
            }
          }
        } else if (dicomParam.getTag() == Tag.StudyDate) {
          String[] range = dicomParam.getValues()[0].split("-");
          LocalDate start = null;
          LocalDate end = null;
          if (range.length == 1) {
            if (dicomParam.getValues()[0].startsWith("-")) {
              end = DicomObjectUtil.getDicomDate(range[0]);
            } else {
              start = DicomObjectUtil.getDicomDate(range[0]);
            }
          } else if (range.length == 2) {
            start = DicomObjectUtil.getDicomDate(range[0]);
            end = DicomObjectUtil.getDicomDate(range[1]);
          }

          startDatePicker.setSelectedDate(start);
          endDatePicker.setSelectedDate(end);
        } else if (dicomParam.getTag() == Tag.PatientSex) {
          String[] values = dicomParam.getValues();
          if (values != null && values.length == 1) {
            Stream.of(TagD.Sex.values())
                .filter(s -> s.getValue().equals(values[0]))
                .findFirst()
                .ifPresent(this::selectPatientSex);
          }
        } else if (dicomParam.getTag() == Tag.PatientBirthDate) {
          String[] values = dicomParam.getValues();
          if (values != null && values.length == 1 && StringUtil.hasText(values[0])) {
            birthDatePicker.setSelectedDate(DicomObjectUtil.getDicomDate(values[0]));
          }
        } else {
          comboTags.setSelectedItem(TagD.get(dicomParam.getTag()));
          tfSearch.setText(dicomParam.getValues()[0]);
        }
      }
      Period p = parameters.getPeriod();
      if (p != null) {
        groupDate.getModel().setSelectedItem(p);
      }
    }
  }

  /** The sex choices and the birth date editor, which accepts a typed date like the study dates. */
  private JPanel buildPatientPanel() {
    comboSex.addItemListener(
        e -> {
          if (e.getStateChange() == ItemEvent.SELECTED) {
            updatePatientButton();
          }
        });
    birthDatePicker.setCloseAfterSelected(true);
    birthDatePicker.addDateSelectionListener(_ -> updatePatientButton());
    JTextField birthDateEditor = birthDatePicker.getEditor();
    birthDateEditor.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
    JLabel sexLabel = new JLabel(Bundles.field(Messages.getString("DicomQrView.patient_sex")));
    sexLabel.setLabelFor(comboSex);
    JLabel birthDateLabel =
        new JLabel(Bundles.field(org.weasis.core.Messages.getString("TagCategory.BIRTH_DATE")));
    birthDateLabel.setLabelFor(birthDateEditor);
    JPanel panel =
        GuiUtils.getFlowLayoutPanel(
            ITEM_SEPARATOR_SMALL,
            ITEM_SEPARATOR,
            sexLabel,
            comboSex,
            GuiUtils.boxHorizontalStrut(BLOCK_SEPARATOR),
            birthDateLabel,
            birthDateEditor);
    panel.setToolTipText(Messages.getString("DicomQrView.patient_filter_tip"));
    return panel;
  }

  /** Shows or folds the patient filters row, and keeps the choice for the next opening. */
  private void setPatientPanelExpanded(boolean expanded) {
    patientPanel.setVisible(expanded);
    getPersistence().setProperty(PATIENT_FILTERS_EXPANDED, String.valueOf(expanded));
    updatePatientButton();
    patientPanel.revalidate();
    patientPanel.repaint();
  }

  /** The selected sex, or null for "Any" (no Patient's Sex matching key). */
  private TagD.Sex getPatientSex() {
    return comboSex.getSelectedItem() instanceof TagD.Sex sex ? sex : null;
  }

  private void selectPatientSex(TagD.Sex sex) {
    if (sex == null) {
      comboSex.setSelectedIndex(0);
    } else {
      comboSex.setSelectedItem(sex);
    }
    updatePatientButton();
  }

  /**
   * When folded, the button shows the active patient filters so that they stay visible: their
   * values in the accent color, cut to a maximum width that keeps the search row without a
   * horizontal scroll bar (the tooltip has the full text). When unfolded, the row shows them and
   * the button only has its title.
   */
  private void updatePatientButton() {
    List<String> values = new ArrayList<>(2);
    TagD.Sex sex = getPatientSex();
    if (sex != null) {
      values.add(sex.toString());
    }
    LocalDate birthDate = birthDatePicker.getSelectedDate();
    if (birthDate != null) {
      values.add(TagUtil.formatDateTime(birthDate));
    }
    boolean expanded = patientPanel != null && patientPanel.isVisible();
    patientButton.setIcon(expanded ? GuiUtils.getUpArrowIcon() : GuiUtils.getDownArrowIcon());
    String tip = Messages.getString("DicomQrView.patient_filter_tip");
    if (expanded || values.isEmpty()) {
      patientButton.setText(Messages.getString("DicomQrView.patient_filters"));
      patientButton.setToolTipText(tip);
      patientButton.putClientProperty(FlatClientProperties.STYLE, null);
    } else {
      // Only the values, as the title would push them past the maximum width
      String text = String.join(", ", values);
      patientButton.setText(text);
      patientButton.setToolTipText(
          "<html><b>"
              + Bundles.labeled(Messages.getString("DicomQrView.patient_filters"), text)
              + "</b><br><br>"
              + tip
              + "</html>"); // NON-NLS
      patientButton.putClientProperty(
          FlatClientProperties.STYLE, "foreground: $Component.accentColor"); // NON-NLS
    }
    patientButton.setPreferredSize(null);
    Dimension size = patientButton.getPreferredSize();
    int maxWidth = GuiUtils.getScaleLength(PATIENT_BUTTON_MAX_WIDTH);
    if (size.width > maxWidth) {
      patientButton.setPreferredSize(new Dimension(maxWidth, size.height));
    }
    patientButton.revalidate();
  }

  private DatePicker buildStudyDatePicker() {
    DatePicker picker = buildDatePicker();
    picker.addDateSelectionListener(dateChangeListener);
    return picker;
  }

  private DatePicker buildDatePicker() {

    DatePicker picker = new DatePicker();
    picker.setStartWeekOnMonday(true);
    JFormattedTextField editor = new JFormattedTextField();
    picker.setEditor(editor);

    JTextField textField = picker.getEditor();
    GuiUtils.setPreferredWidth(textField, 145);
    return picker;
  }

  private void clearItems() {
    tfSearch.setText(null);
    groupMod.selectAll();
    startDatePicker.setSelectedDate(null);
    endDatePicker.setSelectedDate(null);
    comboSex.setSelectedIndex(0);
    birthDatePicker.setSelectedDate(null);
    updatePatientButton();
    currentPeriod = null;
    pageSpinner.removeChangeListener(queryListener);
    pageSpinner.setValue(1);
    pageSpinner.addChangeListener(queryListener);
  }

  private boolean isEmptyQuery(List<DicomParam> p) {
    if (p == null || p.isEmpty()) {
      return true;
    }

    for (DicomParam param : p) {
      String[] values = param.getValues();
      if (values != null) {
        for (String value : values) {
          if (StringUtil.hasText(value)) {
            return false;
          }
        }
      }
    }
    return true;
  }

  private void dicomQuery() {
    stopCurrentProcess();
    showSearchWarning(false, List.of());
    SearchParameters searchParams = buildCurrentSearchParameters("custom"); // NON-NLS
    List<DicomParam> queryParams = searchParams.getParameters();
    if ((Integer) limitSpinner.getValue() < 1 && isEmptyQuery(queryParams)) {
      String message = Messages.getString("DicomQrView.msg_empty_query");
      int response =
          JOptionPane.showOptionDialog(
              WinUtil.getValidComponent(WinUtil.getParentDialog(this)),
              message,
              getTitle(),
              JOptionPane.YES_NO_OPTION,
              JOptionPane.WARNING_MESSAGE,
              null,
              null,
              null);
      if (response != 0) {
        return;
      }
    }

    boolean fuzzy = isFuzzyMatching();
    Attributes clientKeys = RsQuery.clientSideMatchingKeys(queryParams);
    List<QuerySource> sources = getQuerySources();
    if (sources.isEmpty()) {
      JOptionPane.showMessageDialog(
          WinUtil.getValidComponent(this),
          Messages.getString("DicomQrView.no_pacs_configured"),
          getTitle(),
          JOptionPane.WARNING_MESSAGE);
      return;
    }

    int generation = searchGeneration.get();
    CharsetEncoding encoding = (CharsetEncoding) comboCharset.getSelectedItem();
    if (encoding == null) {
      encoding = CharsetEncoding.ISO_IR_192;
    }
    DefaultDicomNode callingNode = (DefaultDicomNode) comboCallingNode.getSelectedItem();
    progressBar.setEnabled(true);
    progressBar.setIndeterminate(true);
    searchWarning.setText("");
    CharsetEncoding queryEncoding = encoding;
    queryExecutor.execute(
        () ->
            searchArchives(
                sources, queryParams, clientKeys, fuzzy, queryEncoding, callingNode, generation));
  }

  private List<QuerySource> getQuerySources() {
    List<QuerySource> sources = new ArrayList<>();
    ComboBoxModel<AbstractDicomNode> model = comboDestinationNode.getModel();
    for (int i = 0; i < model.getSize(); i++) {
      AbstractDicomNode node = model.getElementAt(i);
      if (node instanceof DicomWebNode webNode && webNode.getWebType() == WebType.QIDORS) {
        AuthMethod method = AuthenticationPersistence.getAuthMethod(webNode.getAuthMethodUid());
        if (!OAuth2ServiceFactory.NO_AUTH.equals(method)) {
          if (method == null) {
            continue;
          }
          String oldCode = method.getCode();
          if (method.getToken() == null) {
            continue;
          }
          if (!Objects.equals(oldCode, method.getCode())) {
            AuthenticationPersistence.saveMethod();
          }
        }
        sources.add(new QuerySource(node, method));
      } else if (node instanceof DefaultDicomNode) {
        sources.add(new QuerySource(node, null));
      }
    }
    return sources;
  }

  private void searchArchives(
      List<QuerySource> sources,
      List<DicomParam> queryParams,
      Attributes clientKeys,
      boolean fuzzy,
      CharsetEncoding encoding,
      DefaultDicomNode callingNode,
      int generation) {
    if (generation != searchGeneration.get()) {
      return;
    }
    CompletionService<QueryOutcome> completion = new ExecutorCompletionService<>(queryExecutor);
    for (QuerySource source : sources) {
      if (generation != searchGeneration.get()) {
        return;
      }
      Future<QueryOutcome> future =
          completion.submit(
              () -> queryArchive(source, queryParams, clientKeys, fuzzy, encoding, callingNode));
      queryFutures.add(future);
      if (generation != searchGeneration.get()) {
        future.cancel(true);
        return;
      }
    }

    DicomModel combinedModel = new DicomModel();
    Map<String, QuerySource> sourceByStudy = new LinkedHashMap<>();
    Set<String> seenStudyUids = new HashSet<>();
    List<HttpWarning> warnings = new ArrayList<>();
    boolean fuzzyRejected = false;
    int completed = 0;
    while (completed < sources.size() && generation == searchGeneration.get()) {
      try {
        Future<QueryOutcome> future = completion.take();
        completed++;
        QueryOutcome outcome = future.get();
        warnings.addAll(outcome.warnings());
        fuzzyRejected |= outcome.fuzzyRejected();
        if (StringUtil.hasText(outcome.error())) {
          LOGGER.warn("PACS query failed for {}: {}", outcome.source().node(), outcome.error());
        }
        if (outcome.model() != null) {
          mergeQueryModel(
              combinedModel, outcome.model(), outcome.source(), sourceByStudy, seenStudyUids);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
      } catch (ExecutionException | CancellationException e) {
        LOGGER.warn("A concurrent PACS query did not complete successfully", e);
      }
    }
    if (generation != searchGeneration.get()) {
      return;
    }

    Map<String, QuerySource> finalSources = Map.copyOf(sourceByStudy);
    List<HttpWarning> finalWarnings = List.copyOf(warnings);
    boolean finalFuzzyRejected = fuzzyRejected;
    GuiExecutor.execute(
        () -> {
          if (generation != searchGeneration.get()) {
            return;
          }
          studySources = finalSources;
          tree.setRetrieveTreeModel(new RetrieveTreeModel(combinedModel));
          tree.revalidate();
          tree.repaint();
          refreshStudyTable();
          progressBar.setEnabled(false);
          progressBar.setIndeterminate(false);
          showSearchWarning(finalFuzzyRejected, finalWarnings);
        });
    synchronized (queryFutures) {
      queryFutures.clear();
    }
  }

  private QueryOutcome queryArchive(
      QuerySource source,
      List<DicomParam> queryParams,
      Attributes clientKeys,
      boolean fuzzy,
      CharsetEncoding encoding,
      DefaultDicomNode callingNode) {
    AbstractDicomNode node = source.node();
    if (node instanceof DefaultDicomNode dicomNode) {
      List<DicomParam> paramsList = new ArrayList<>(queryParams);
      paramsList.add(new DicomParam(Tag.SpecificCharacterSet, encoding.getLabel()));
      addReturnTags(paramsList, CFind.PatientName);
      addReturnTags(paramsList, CFind.PatientID);
      addReturnTags(paramsList, CFind.PatientSex);
      addReturnTags(paramsList, CFind.PatientBirthDate);
      addReturnTags(paramsList, CFind.IssuerOfPatientID);
      addReturnTags(paramsList, CFind.StudyInstanceUID);
      addReturnTags(paramsList, CFind.StudyDescription);
      addReturnTags(paramsList, CFind.StudyDate);
      addReturnTags(paramsList, CFind.StudyTime);
      addReturnTags(paramsList, CFind.AccessionNumber);
      addReturnTags(paramsList, CFind.ReferringPhysicianName);
      addReturnTags(paramsList, CFind.StudyID);
      addReturnTags(paramsList, new DicomParam(Tag.ModalitiesInStudy));
      addReturnTags(paramsList, new DicomParam(Tag.NumberOfStudyRelatedSeries));
      addReturnTags(paramsList, new DicomParam(Tag.NumberOfStudyRelatedInstances));

      if (callingNode == null) {
        return new QueryOutcome(source, null, List.of(), false, "No calling node is configured");
      }
      AdvancedParams params = new AdvancedParams();
      ConnectOptions connectOptions = new ConnectOptions();
      connectOptions.setConnectTimeout(3000);
      connectOptions.setAcceptTimeout(5000);
      params.setConnectOptions(connectOptions);
      if (fuzzy) {
        params.setQueryOptions(EnumSet.of(QueryOption.FUZZY));
      }
      DicomState state =
          CFind.process(
              params,
              callingNode.getDicomNodeWithOnlyAET(),
              dicomNode.getDicomNode(),
              0,
              QueryRetrieveLevel.STUDY,
              paramsList.toArray(new DicomParam[0]));
      if (state.getStatus() != Status.Success) {
        return new QueryOutcome(source, null, List.of(), false, state.getMessage());
      }
      DicomModel result = buildDicomModel(state, clientKeys);
      return new QueryOutcome(
          source,
          result,
          List.of(),
          state.getRejectedQueryOptions().contains(QueryOption.FUZZY),
          null);
    }

    if (node instanceof DicomWebNode webNode) {
      Properties props = new Properties();
      props.setProperty(RsQueryParams.P_DICOMWEB_URL, webNode.getUrl().toString());
      RsQuery query =
          new RsQuery(
              new DicomModel(), props, queryParams, source.authMethod(), webNode.getHeaders());
      query.setFuzzyMatching(fuzzy);
      try {
        query.call();
        List<HttpWarning> responseWarnings = query.getWarnings();
        return new QueryOutcome(
            source,
            query.getDicomModel(),
            responseWarnings,
            fuzzy && isFuzzyRejected(responseWarnings),
            null);
      } catch (Exception e) {
        return new QueryOutcome(source, null, List.of(), false, e.getMessage());
      }
    }
    return new QueryOutcome(source, null, List.of(), false, "Unsupported PACS type");
  }

  private static DicomModel buildDicomModel(DicomState state, Attributes clientKeys) {
    DicomModel dicomModel = new DicomModel();
    List<Attributes> items = state.getDicomRSP();
    if (items != null) {
      for (Attributes item : items) {
        if (item != null && RsQuery.matchesClientSide(item, clientKeys)) {
          RsQuery.populateDicomModel(dicomModel, item);
        }
      }
    }
    return dicomModel;
  }

  private static void mergeQueryModel(
      DicomModel destination,
      DicomModel sourceModel,
      QuerySource source,
      Map<String, QuerySource> sourceByStudy,
      Set<String> seenStudyUids) {
    for (MediaSeriesGroup sourcePatient : sourceModel.getChildren(MediaSeriesGroupNode.rootNode)) {
      String patientUid = Objects.toString(sourcePatient.getTagValue(TagW.PatientPseudoUID), null);
      if (!StringUtil.hasText(patientUid)) {
        continue;
      }
      MediaSeriesGroup patient =
          destination.getHierarchyNode(MediaSeriesGroupNode.rootNode, patientUid);
      if (patient == null) {
        patient =
            new MediaSeriesGroupNode(
                TagW.PatientPseudoUID, patientUid, DicomModel.patient.tagView());
        copyGroupTags(sourcePatient, patient);
        destination.addHierarchyNode(MediaSeriesGroupNode.rootNode, patient);
      }
      for (MediaSeriesGroup sourceStudy : sourceModel.getChildren(sourcePatient)) {
        String studyUid = TagD.getTagValue(sourceStudy, Tag.StudyInstanceUID, String.class);
        if (!StringUtil.hasText(studyUid) || !seenStudyUids.add(studyUid)) {
          continue;
        }
        MediaSeriesGroup study =
            new MediaSeriesGroupNode(
                TagD.getUID(Level.STUDY), studyUid, DicomModel.study.tagView());
        copyGroupTags(sourceStudy, study);
        destination.addHierarchyNode(patient, study);
        sourceByStudy.put(studyUid, source);
      }
    }
  }

  private static void copyGroupTags(MediaSeriesGroup source, MediaSeriesGroup destination) {
    var tags = source.getTagEntrySetIterator();
    while (tags.hasNext()) {
      var entry = tags.next();
      destination.setTag(entry.getKey(), entry.getValue());
    }
  }

  private static void addReturnTags(List<DicomParam> list, DicomParam p) {
    if (list.stream().noneMatch(d -> d.getTag() == p.getTag())) {
      list.add(p);
    }
  }

  private void displayResult(DicomState state, Attributes clientKeys) {
    List<Attributes> items = state.getDicomRSP();
    DicomModel dicomModel = new DicomModel();
    if (items != null) {
      for (int i = 0; i < items.size(); i++) {
        Attributes item = items.get(i);
        if (item == null) {
          continue;
        }
        if (LOGGER.isTraceEnabled()) {
          LOGGER.trace("===========================================");
          LOGGER.trace("CFind Item {}", (i + 1));
          LOGGER.trace("===========================================");
          LOGGER.trace("{}", item.toString(100, 150));
        }

        if (RsQuery.matchesClientSide(item, clientKeys)) {
          RsQuery.populateDicomModel(dicomModel, item);
        }
      }
    }
    tree.setRetrieveTreeModel(new RetrieveTreeModel(dicomModel));
    tree.revalidate();
    tree.repaint();
    refreshStudyTable();
  }

  protected void initialize(boolean firstTime) {
    if (firstTime) {
      initNodeList();
    }
    int lastTemplate = StringUtil.getInt(getPersistence().getProperty(LAST_SEL_TEMPLATE), 0);
    if (lastTemplate >= templateComboBox.getItemCount()) {
      lastTemplate = 0;
    }
    templateComboBox.setSelectedIndex(lastTemplate);
  }

  private void initNodeList() {
    comboCallingNode.removeAllItems();
    AbstractDicomNode.loadDicomNodes(
        comboCallingNode,
        AbstractDicomNode.Type.DICOM_CALLING,
        AbstractDicomNode.UsageType.RETRIEVE);
    AbstractDicomNode.restoreNodeSelection(
        getPersistence(), comboCallingNode.getModel(), LAST_CALLING_NODE);

    comboDestinationNode.removeActionListener(destNodeListener);
    comboDestinationNode.removeAllItems();
    AbstractDicomNode.loadDicomNodes(
        comboDestinationNode, AbstractDicomNode.Type.DICOM, UsageType.RETRIEVE);
    AbstractDicomNode.loadDicomNodes(
        comboDestinationNode, AbstractDicomNode.Type.WEB, UsageType.RETRIEVE, WebType.QIDORS);
    AbstractDicomNode.restoreNodeSelection(
        getPersistence(), comboDestinationNode.getModel(), LAST_SEL_NODE);
    String lastType = getPersistence().getProperty(LAST_RETRIEVE_TYPE);
    if (lastType != null) {
      try {
        comboDicomRetrieveType.setSelectedItem(RetrieveType.valueOf(lastType));
      } catch (Exception e) {
        // Do nothing
      }
    }
    String lastCharset = getPersistence().getProperty(LAST_DICOM_CHARSET);
    if (lastCharset != null) {
      try {
        comboCharset.setSelectedItem(CharsetEncoding.fromCode(lastCharset));
      } catch (Exception e) {
        // Do nothing
      }
    }

    applySelectedArchive();
    comboDestinationNode.addActionListener(destNodeListener);
  }

  private void applySelectedArchive() {
    Object selectedItem = comboDestinationNode.getSelectedItem();
    boolean dcmOption = selectedItem instanceof DefaultDicomNode;
    lblCalling.setEnabled(dcmOption);
    lblRetrieve.setEnabled(dcmOption);
    comboDicomRetrieveType.setEnabled(dcmOption);
    comboCallingNode.setEnabled(dcmOption);
    lblCharset.setEnabled(dcmOption);
    comboCharset.setEnabled(dcmOption);
    pageSpinner.setEnabled(!dcmOption);
    pageSpinner.removeChangeListener(queryListener);
    pageSpinner.setValue(1);
    pageSpinner.addChangeListener(queryListener);
    stopCurrentProcess();
  }

  public void resetSettingsToDefault() {
    initialize(false);
  }

  private SearchParameters buildCurrentSearchParameters(String title) {
    SearchParameters p = new SearchParameters(title);
    // Get value in text field
    String sTagValue = tfSearch.getText();
    TagW item = (TagW) comboTags.getSelectedItem();
    if (item != null) {
      p.getParameters().add(new DicomParam(item.getId(), sTagValue));
    }

    // Get modalities selection
    String[] list = null;
    if (groupMod.getModelList().stream().anyMatch(c -> !c.isSelected())) {
      list =
          groupMod.getModelList().stream()
              .filter(c -> c.isSelected() && c.getObject() instanceof Modality)
              .map(c -> ((Modality) c.getObject()).name())
              .toArray(String[]::new);
    }
    p.getParameters().add(new DicomParam(Tag.ModalitiesInStudy, list));

    LocalDate sDate = startDatePicker.getSelectedDate();
    LocalDate eDate = endDatePicker.getSelectedDate();
    String range = "";
    if (sDate != null || eDate != null) {
      range = TagD.formatDicomDate(sDate) + "-" + TagD.formatDicomDate(eDate);
    }
    p.getParameters().add(new DicomParam(Tag.StudyDate, range));
    TagD.Sex sex = getPatientSex();
    if (sex != null) {
      p.getParameters().add(new DicomParam(Tag.PatientSex, sex.getValue()));
    }
    LocalDate birthDate = birthDatePicker.getSelectedDate();
    if (birthDate != null) {
      p.getParameters().add(new DicomParam(Tag.PatientBirthDate, TagD.formatDicomDate(birthDate)));
    }
    p.setPeriod(currentPeriod);
    return p;
  }

  public void applyChange() {
    AbstractDicomNode.nodeSelectionPersistence(
        getPersistence(),
        (AbstractDicomNode) comboDestinationNode.getSelectedItem(),
        LAST_SEL_NODE);
    AbstractDicomNode.nodeSelectionPersistence(
        getPersistence(),
        (AbstractDicomNode) comboCallingNode.getSelectedItem(),
        LAST_CALLING_NODE);
    RetrieveType type = (RetrieveType) comboDicomRetrieveType.getSelectedItem();
    WProperties persistence = getPersistence();
    if (type != null) {
      persistence.setProperty(LAST_RETRIEVE_TYPE, type.name());
    }
    CharsetEncoding charset = (CharsetEncoding) comboCharset.getSelectedItem();
    if (charset != null) {
      persistence.setProperty(LAST_DICOM_CHARSET, charset.getCode());
    }

    persistence.setProperty(LAST_RETRIEVE_LIMIT, String.valueOf(limitSpinner.getValue()));

    persistence.setProperty(LAST_SEL_TEMPLATE, String.valueOf(templateComboBox.getSelectedIndex()));

    saveTemplates(templateComboBox);
  }

  /** Saves the templates of the combo box, the two built-in ones left out. */
  public void saveTemplates(JComboBox<? extends SearchParameters> comboBox) {
    List<SearchParameters> templates = new ArrayList<>();
    for (int i = 2; i < comboBox.getItemCount(); i++) {
      templates.add(comboBox.getItemAt(i));
    }
    SearchParameters.saveSearchParameters(templates);
  }

  protected void updateChanges() {}

  protected void stopCurrentProcess() {
    searchGeneration.incrementAndGet();
    synchronized (queryFutures) {
      queryFutures.forEach(future -> future.cancel(true));
      queryFutures.clear();
    }
    final QueryProcess t = process;
    if (t != null) {
      process = null;
      t.running.set(false);
      t.interrupt();
    }
    GuiExecutor.execute(
        () -> {
          progressBar.setEnabled(false);
          progressBar.setIndeterminate(false);
          tree.setRetrieveTreeModel(new RetrieveTreeModel());
          tree.revalidate();
          tree.repaint();
          studySources = Map.of();
          refreshStudyTable();
        });
  }

  @Override
  public void closeAdditionalWindow() {
    applyChange();
    stopCurrentProcess();
    executor.shutdownNow();
    queryExecutor.shutdownNow();
  }

  @Override
  public void resetToDefaultValues() {}

  /**
   * Collects the checked studies and series. The checkbox tree propagates the state, so a fully
   * checked study is reported as a study path and a partial one only through its series paths.
   */
  private RetrieveSelection getSelection(TreePath[] paths) {
    RetrieveSelection selection = new RetrieveSelection();
    for (TreePath treePath : paths) {
      if (!(treePath.getLastPathComponent() instanceof DefaultMutableTreeNode node)
          || !(node.getUserObject() instanceof MediaSeriesGroup group)) {
        continue;
      }
      if (treePath.getPathCount() == STUDY_LEVEL) {
        String uid = TagD.getTagValue(group, Tag.StudyInstanceUID, String.class);
        if (StringUtil.hasText(uid)) {
          selection.addStudy(uid);
        }
      } else if (treePath.getPathCount() == SERIES_LEVEL) {
        addSeriesSelection(selection, treePath, group);
      }
    }
    return selection;
  }

  private static void addSeriesSelection(
      RetrieveSelection selection, TreePath seriesPath, MediaSeriesGroup series) {
    String seriesUid = TagD.getTagValue(series, Tag.SeriesInstanceUID, String.class);
    if (!StringUtil.hasText(seriesUid)
        || !(seriesPath.getParentPath().getLastPathComponent()
            instanceof DefaultMutableTreeNode studyNode)
        || !(studyNode.getUserObject() instanceof MediaSeriesGroup study)) {
      return;
    }
    String studyUid = TagD.getTagValue(study, Tag.StudyInstanceUID, String.class);
    if (StringUtil.hasText(studyUid)) {
      selection.addSeries(studyUid, seriesUid);
    }
  }

  /** Queries the series of an expanded study and adds them to the tree. */
  private void loadSeriesInTree(RetrieveTreeModel treeModel, DefaultMutableTreeNode studyNode) {
    MediaSeriesGroup study = (MediaSeriesGroup) studyNode.getUserObject();
    String studyUid = TagD.getTagValue(study, Tag.StudyInstanceUID, String.class);
    Object selectedItem = comboDestinationNode.getSelectedItem();
    if (!StringUtil.hasText(studyUid)) {
      treeModel.removePlaceholder(studyNode);
      return;
    }
    treeModel.setPlaceholderLoading(studyNode, true);
    executor.execute(
        () -> {
          List<Attributes> datasets = querySeries(selectedItem, studyUid);
          GuiExecutor.execute(
              () -> {
                if (tree.getRetrieveTreeModel() != treeModel) {
                  return; // A new query has replaced the result
                }
                if (datasets == null) {
                  // The query failed: leave the placeholder so it can be tried again
                  treeModel.setPlaceholderLoading(studyNode, false);
                } else if (datasets.isEmpty()) {
                  treeModel.removePlaceholder(studyNode);
                } else {
                  treeModel.setSeriesNodes(
                      studyNode, buildQuerySeries(treeModel.getDicomModel(), study, datasets));
                }
              });
        });
  }

  /** Runs the series level query matching the archive type, null when it failed. */
  private List<Attributes> querySeries(Object selectedItem, String studyUid) {
    return querySeries(selectedItem, studyUid, authMethod);
  }

  private List<Attributes> querySeries(
      Object selectedItem, String studyUid, AuthMethod sourceAuth) {
    try {
      if (selectedItem instanceof DefaultDicomNode node) {
        return findSeries(node, studyUid);
      }
      if (selectedItem instanceof DicomWebNode node) {
        String url = RsQueryResult.seriesQueryUrl(node.getUrl().toString(), studyUid, null);
        LOGGER.debug(RsQueryResult.QIDO_REQUEST, url);
        return RsQueryResult.parseJSON(
            url, sourceAuth, RsQueryResult.jsonQueryParameters(node.getHeaders()));
      }
    } catch (Exception e) {
      LOGGER.error("Query the series of study {}", studyUid, e);
    }
    return null;
  }

  private List<Attributes> findSeries(DefaultDicomNode node, String studyUid) {
    DefaultDicomNode callingNode = (DefaultDicomNode) comboCallingNode.getSelectedItem();
    if (callingNode == null) {
      return null;
    }
    AdvancedParams params = new AdvancedParams();
    ConnectOptions connectOptions = new ConnectOptions();
    connectOptions.setConnectTimeout(3000);
    connectOptions.setAcceptTimeout(5000);
    params.setConnectOptions(connectOptions);

    DicomParam[] keys = {
      new DicomParam(Tag.StudyInstanceUID, studyUid),
      CFind.SeriesInstanceUID,
      CFind.Modality,
      CFind.SeriesNumber,
      CFind.SeriesDescription,
      new DicomParam(Tag.NumberOfSeriesRelatedInstances)
    };
    DicomState state =
        CFind.process(
            params,
            callingNode.getDicomNodeWithOnlyAET(),
            node.getDicomNode(),
            0,
            QueryRetrieveLevel.SERIES,
            keys);
    if (state.getStatus() != Status.Success && state.getDicomRSP() == null) {
      LOGGER.error("Dicom C-FIND series error: {}", state.getMessage());
    }
    return state.getDicomRSP();
  }

  /** Adds the queried series to the result model and returns them in query order. */
  private static List<Series<?>> buildQuerySeries(
      DicomModel queryModel, MediaSeriesGroup study, List<Attributes> datasets) {
    List<Series<?>> list = new ArrayList<>(datasets.size());
    for (Attributes dataset : datasets) {
      String seriesUid = dataset.getString(Tag.SeriesInstanceUID);
      if (!StringUtil.hasText(seriesUid)) {
        continue;
      }
      if (queryModel.getHierarchyNode(study, seriesUid) instanceof Series<?> existing) {
        list.add(existing);
        continue;
      }
      DicomSeries series = new DicomSeries(seriesUid);
      series.setTag(TagD.get(Tag.SeriesInstanceUID), seriesUid);
      for (TagW tag :
          TagD.getTagFromIDs(
              Tag.Modality,
              Tag.SeriesNumber,
              Tag.SeriesDescription,
              Tag.NumberOfSeriesRelatedInstances)) {
        tag.readValue(dataset, series);
      }
      queryModel.addHierarchyNode(study, series);
      list.add(series);
    }
    return list;
  }

  private record QuerySource(AbstractDicomNode node, AuthMethod authMethod) {}

  private record QueryOutcome(
      QuerySource source,
      DicomModel model,
      List<HttpWarning> warnings,
      boolean fuzzyRejected,
      String error) {}

  private record StudyRow(MediaSeriesGroup patient, MediaSeriesGroup study, QuerySource source) {}

  private record SeriesRow(MediaSeriesGroup study, Series<?> series) {}

  private final class StudyTableModel extends AbstractTableModel {
    private final List<StudyRow> rows = new ArrayList<>();
    private final String[] columns = {
      Messages.getString("DicomQrView.column_exam_date"),
      Messages.getString("DicomQrView.column_patient_name"),
      Messages.getString("DicomQrView.column_birth_date"),
      Messages.getString("DicomQrView.column_patient_id"),
      Messages.getString("DicomQrView.column_accession"),
      Messages.getString("DicomQrView.column_modality"),
      Messages.getString("DicomQrView.column_study_description"),
      Messages.getString("DicomQrView.column_referring_physician"),
      Messages.getString("DicomQrView.column_source_pacs")
    };

    @Override
    public int getRowCount() {
      return rows.size();
    }

    @Override
    public int getColumnCount() {
      return columns.length;
    }

    @Override
    public String getColumnName(int column) {
      return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
      StudyRow row = rows.get(rowIndex);
      return switch (columnIndex) {
        case 0 -> formatDicomDate(studyValue(row.study(), Tag.StudyDate));
        case 1 -> patientValue(row.patient(), Tag.PatientName);
        case 2 -> formatDicomDate(patientValue(row.patient(), Tag.PatientBirthDate));
        case 3 -> patientValue(row.patient(), Tag.PatientID);
        case 4 -> studyValue(row.study(), Tag.AccessionNumber);
        case 5 -> studyValue(row.study(), Tag.ModalitiesInStudy);
        case 6 -> studyValue(row.study(), Tag.StudyDescription);
        case 7 -> studyValue(row.study(), Tag.ReferringPhysicianName);
        case 8 -> row.source() == null ? "" : row.source().node().toString();
        default -> "";
      };
    }

    private StudyRow getStudy(int row) {
      return rows.get(row);
    }

    private void setRows(List<StudyRow> values) {
      rows.clear();
      rows.addAll(values);
      fireTableDataChanged();
    }
  }

  private final class SeriesTableModel extends AbstractTableModel {
    private final List<SeriesRow> rows = new ArrayList<>();
    private final String[] columns = {
      Messages.getString("DicomQrView.column_series_no"),
      Messages.getString("DicomQrView.column_modality"),
      Messages.getString("DicomQrView.column_series_description"),
      Messages.getString("DicomQrView.column_images"),
      Messages.getString("DicomQrView.column_series_uid")
    };

    @Override
    public int getRowCount() {
      return rows.size();
    }

    @Override
    public int getColumnCount() {
      return columns.length;
    }

    @Override
    public String getColumnName(int column) {
      return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
      SeriesRow row = rows.get(rowIndex);
      return switch (columnIndex) {
        case 0 -> seriesValue(row.series(), Tag.SeriesNumber);
        case 1 -> seriesValue(row.series(), Tag.Modality);
        case 2 -> seriesValue(row.series(), Tag.SeriesDescription);
        case 3 -> seriesValue(row.series(), Tag.NumberOfSeriesRelatedInstances);
        case 4 -> seriesValue(row.series(), Tag.SeriesInstanceUID);
        default -> "";
      };
    }

    private SeriesRow getSeries(int row) {
      return rows.get(row);
    }

    private void setRows(MediaSeriesGroup study, List<Series<?>> values) {
      rows.clear();
      values.forEach(series -> rows.add(new SeriesRow(study, series)));
      fireTableDataChanged();
    }
  }

  private static String patientValue(MediaSeriesGroup group, int tag) {
    return group == null ? "" : Objects.toString(TagD.getTagValue(group, tag), "");
  }

  private static String studyValue(MediaSeriesGroup group, int tag) {
    return group == null ? "" : Objects.toString(TagD.getTagValue(group, tag), "");
  }

  private static String seriesValue(Series<?> group, int tag) {
    return group == null ? "" : Objects.toString(TagD.getTagValue(group, tag), "");
  }

  private static String formatDicomDate(String value) {
    if (value != null && value.length() == 8 && value.chars().allMatch(Character::isDigit)) {
      return value.substring(0, 4) + "-" + value.substring(4, 6) + "-" + value.substring(6);
    }
    return value;
  }

  private void refreshStudyTable() {
    DicomModel model = getDicomModel();
    List<StudyRow> rows = new ArrayList<>();
    for (MediaSeriesGroup patient : model.getChildren(MediaSeriesGroupNode.rootNode)) {
      for (MediaSeriesGroup study : model.getChildren(patient)) {
        String studyUid = TagD.getTagValue(study, Tag.StudyInstanceUID, String.class);
        rows.add(new StudyRow(patient, study, studySources.get(studyUid)));
      }
    }
    selectedTableStudy = null;
    seriesTableModel.setRows(null, List.of());
    studyTableModel.setRows(rows);
  }

  private void displaySelectedStudySeries() {
    int selected = studyTable.getSelectedRow();
    if (selected < 0) {
      selectedTableStudy = null;
      seriesTableModel.setRows(null, List.of());
      return;
    }
    StudyRow row = studyTableModel.getStudy(studyTable.convertRowIndexToModel(selected));
    selectedTableStudy = row.study();
    seriesTable.clearSelection();
    seriesTableModel.setRows(null, List.of());
    String studyUid = TagD.getTagValue(row.study(), Tag.StudyInstanceUID, String.class);
    QuerySource source = row.source();
    Object archive = source == null ? comboDestinationNode.getSelectedItem() : source.node();
    AuthMethod sourceAuth = source == null ? authMethod : source.authMethod();
    executor.execute(
        () -> {
          List<Attributes> datasets = querySeries(archive, studyUid, sourceAuth);
          GuiExecutor.execute(
              () -> {
                if (selectedTableStudy != row.study() || datasets == null) {
                  return;
                }
                seriesTableModel.setRows(
                    row.study(), buildQuerySeries(getDicomModel(), row.study(), datasets));
              });
        });
  }

  private RetrieveSelection selectionForCurrentRows() {
    RetrieveSelection selection = new RetrieveSelection();
    int studyIndex = studyTable.getSelectedRow();
    if (studyIndex < 0) {
      return selection;
    }
    StudyRow study = studyTableModel.getStudy(studyTable.convertRowIndexToModel(studyIndex));
    int seriesIndex = seriesTable.getSelectedRow();
    String studyUid = TagD.getTagValue(study.study(), Tag.StudyInstanceUID, String.class);
    if (!StringUtil.hasText(studyUid)) {
      return selection;
    }
    if (seriesIndex < 0) {
      selection.addStudy(studyUid);
    } else {
      SeriesRow series =
          seriesTableModel.getSeries(seriesTable.convertRowIndexToModel(seriesIndex));
      String seriesUid = TagD.getTagValue(series.series(), Tag.SeriesInstanceUID, String.class);
      if (StringUtil.hasText(seriesUid)) {
        selection.addSeries(studyUid, seriesUid);
      }
    }
    return selection;
  }

  private void importPatientAndClose(StudyRow selected) {
    Map<QuerySource, RetrieveSelection> selections = new LinkedHashMap<>();
    for (int i = 0; i < studyTableModel.getRowCount(); i++) {
      StudyRow row = studyTableModel.getStudy(i);
      if (row.patient() == selected.patient()) {
        String uid = TagD.getTagValue(row.study(), Tag.StudyInstanceUID, String.class);
        if (StringUtil.hasText(uid)) {
          selections.computeIfAbsent(row.source(), _ -> new RetrieveSelection()).addStudy(uid);
        }
      }
    }
    DicomModel explorerModel = getExplorerDicomModel();
    if (selections.values().stream().allMatch(RetrieveSelection::isEmpty)
        || explorerModel == null) {
      return;
    }
    selections.forEach(
        (source, retrieveSelection) -> runRetrieve(retrieveSelection, explorerModel, source));
    java.awt.Window dialog = SwingUtilities.getWindowAncestor(this);
    if (dialog != null) {
      dialog.dispose();
    }
  }

  private void openSelectedSeries() {
    int studyIndex = studyTable.getSelectedRow();
    int seriesIndex = seriesTable.getSelectedRow();
    if (studyIndex >= 0 && seriesIndex >= 0) {
      runRetrieve(selectionForCurrentRows(), getExplorerDicomModel(), getSelectedQuerySource());
    }
  }

  private QuerySource getSelectedQuerySource() {
    int selected = studyTable.getSelectedRow();
    if (selected >= 0) {
      StudyRow row = studyTableModel.getStudy(studyTable.convertRowIndexToModel(selected));
      if (row.source() != null) {
        return row.source();
      }
    }
    return new QuerySource((AbstractDicomNode) comboDestinationNode.getSelectedItem(), authMethod);
  }

  private DicomModel getExplorerDicomModel() {
    DataExplorerView view = GuiUtils.getUICore().getExplorerPlugin(DicomExplorer.NAME);
    return view != null && view.getDataExplorerModel() instanceof DicomModel model ? model : null;
  }

  private void runRetrieve(
      RetrieveSelection selection, DicomModel explorerModel, QuerySource source) {
    if (selection.isEmpty() || explorerModel == null) {
      return;
    }
    QuerySource selectedSource =
        source == null
            ? new QuerySource(
                (AbstractDicomNode) comboDestinationNode.getSelectedItem(), authMethod)
            : source;
    if (selectedSource.node() == null) {
      return;
    }
    DicomWebNode webRetrieveNode = null;
    if (selectedSource.node() instanceof DicomWebNode webNode
        && webNode.getWebType() == WebType.QIDORS) {
      List<AbstractDicomNode> webNodes =
          AbstractDicomNode.loadDicomNodes(
              AbstractDicomNode.Type.WEB, AbstractDicomNode.UsageType.RETRIEVE, WebType.WADORS);
      String host = RetrieveTask.getHostname(webNode.getUrl().getHost());
      String message = Messages.getString("DicomQrView.no.url.matches.with.the.qido");
      webRetrieveNode = RetrieveTask.getWadoUrl(this, host, webNodes, message);
      if (webRetrieveNode == null) {
        return;
      }
      retrieveNode = webRetrieveNode;
    }
    executor.execute(
        new RetrieveTask(
            selection,
            explorerModel,
            this,
            selectedSource.node(),
            webRetrieveNode,
            selectedSource.authMethod()));
  }

  @Override
  public void importDICOM(DicomModel explorerDcmModel, JProgressBar info) {
    runRetrieve(selectionForCurrentRows(), explorerDcmModel, getSelectedQuerySource());
  }

  public JComboBox<AbstractDicomNode> getComboDestinationNode() {
    return comboDestinationNode;
  }

  public JComboBox<RetrieveType> getComboDicomRetrieveType() {
    return comboDicomRetrieveType;
  }

  public JComboBox<AbstractDicomNode> getComboCallingNode() {
    return comboCallingNode;
  }

  public DicomListener getDicomListener() {
    return dicomListener;
  }

  public DicomModel getDicomModel() {
    return tree.getRetrieveTreeModel().getDicomModel();
  }

  public DicomWebNode getRetrieveNode() {
    return retrieveNode;
  }

  public AuthMethod getAuthMethod() {
    return authMethod;
  }

  static class QueryProcess extends Thread {
    AtomicBoolean running;

    public QueryProcess(Runnable runnable, String name, AtomicBoolean running) {
      super(runnable, name);
      this.running = running;
    }
  }
}
