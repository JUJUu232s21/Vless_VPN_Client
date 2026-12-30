import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.GravityCompat;

import com.google.android.material.snackbar.Snackbar;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private final ActivityResultLauncher<String[]> openDocumentLauncher = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
        if (uri != null) {
            readVlessKeysFromUri(uri);
        }
    });
    private static final String TAG = "MainActivity";
    private PermissionHelper permissionHelper;
    private ActivityResultLauncher<Intent> vpnPermissionLauncher;
    private EditText vlessconnect_text;
    private ImageView btnStartVpn;
    private ListView listSettings;
    List<String> dataList = new ArrayList<>();
    private SimpleTextAdapter adapter;
    private ListView saveConfigs;
    private List<String> configList = new ArrayList<>();
    private List<String> filteredConfigList = new ArrayList<>();
    private SimpleTextAdapter configAdapter;
    private LinearLayout addconfigs;
    private TextView settingtxt;
    private TextView configtxt;
    private LinearLayout addVlessTxt;
    private LinearLayout DeleteConfig;
    private EditText serchText;
    private ImageView closeedittext;
    private ImageView OpenMoreVPN;
    private LinearLayout manyvless;
    private ImageView nazads;
    private ListView LikConfigsSelect;
    private final List<String> likedConfigList = new ArrayList<>();
    private final List<LikedConfAdapter.LikedConfItem> likedConfItems = new ArrayList<>();
    private LikedConfAdapter likedAdapter;
    private LinearLayout topcont;
    private androidx.drawerlayout.widget.DrawerLayout drawerLayout;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (manyvless.getVisibility() == View.VISIBLE) {
                    manyvless.setVisibility(View.GONE);
                    CloseKeyBoard();
                    if (drawerLayout != null) {
                        drawerLayout.setDrawerLockMode(androidx.drawerlayout.widget.DrawerLayout.LOCK_MODE_UNLOCKED);
                    }
                } else {
                    finish();
                    overridePendingTransition(0 , 0);
                }
            }
        });

        permissionHelper = new PermissionHelper(this);

        drawerLayout = findViewById(R.id.drawerLayout);
        if (drawerLayout != null) {
            try {
                java.lang.reflect.Field draggerField = androidx.drawerlayout.widget.DrawerLayout.class.getDeclaredField("mLeftDragger");
                draggerField.setAccessible(true);
                Object dragger = draggerField.get(drawerLayout);
                if (dragger != null) {
                    java.lang.reflect.Field edgeSizeField = dragger.getClass().getDeclaredField("mEdgeSize");
                    edgeSizeField.setAccessible(true);
                    int edgeSize = edgeSizeField.getInt(dragger);
                    int newEdgeSize = (int) (getResources().getDisplayMetrics().widthPixels * 0.5f);
                    edgeSizeField.setInt(dragger, Math.max(edgeSize, newEdgeSize));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error setting drawer edge size", e);
            }

            drawerLayout.addDrawerListener(new androidx.drawerlayout.widget.DrawerLayout.SimpleDrawerListener() {
                @Override
                public void onDrawerClosed(View drawerView) {
                    if (serchText != null) {
                        serchText.clearFocus();
                    }
                    CloseKeyBoard();
                }

                @Override
                public void onDrawerStateChanged(int newState) {
                    if (newState == androidx.drawerlayout.widget.DrawerLayout.STATE_SETTLING || newState == androidx.drawerlayout.widget.DrawerLayout.STATE_DRAGGING) {
                        CloseKeyBoard();
                        if (serchText != null) {
                            serchText.clearFocus();
                        }
                    }
                }
            });
        }

        ImageView leftMenuOpen = findViewById(R.id.left_Menu_Open);
        if (leftMenuOpen != null && drawerLayout != null) {
            leftMenuOpen.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        }

        listSettings = findViewById(R.id.listSettings);
        adapter = new SimpleTextAdapter(this, dataList);
        listSettings.setAdapter(adapter);

        addconfigs = findViewById(R.id.addconfigs);
        closeedittext = findViewById(R.id.closeedittext);
        saveConfigs = findViewById(R.id.saveConfigs);
        manyvless = findViewById(R.id.manyvless);
        addVlessTxt = findViewById(R.id.addVlessTxt);
        topcont = findViewById(R.id.topcont);
        OpenMoreVPN = findViewById(R.id.OpenMoreVPN);
        serchText = findViewById(R.id.serchText);
        nazads = findViewById(R.id.nazads);
        DeleteConfig = findViewById(R.id.DeleteConfig);
        settingtxt = findViewById(R.id.settingtxt);
        configtxt = findViewById(R.id.configtxt);

        configAdapter = new SimpleTextAdapter(this, filteredConfigList);
        saveConfigs.setAdapter(configAdapter);
        loadSavedConfigs();

        LikConfigsSelect = findViewById(R.id.LikConfigsSelect);
        likedAdapter = new LikedConfAdapter(this, likedConfItems);
        if (LikConfigsSelect != null) {
            LikConfigsSelect.setAdapter(likedAdapter);

            LikConfigsSelect.setOnItemClickListener((parent, view, position, id) -> {
                if (isVpnRunning()) {
                    Toast.makeText(this, "Отключите VPN для смены конфига!", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (position < 0 || position >= likedConfigList.size()) return;
                String selectedConfig = likedConfigList.get(position);
                vlessconnect_text.setText(selectedConfig);
                getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit().putString("vless_link", selectedConfig).apply();
                manyvless.setVisibility(View.GONE);
                CloseKeyBoard();
                if (drawerLayout != null) {
                    drawerLayout.closeDrawers();
                    drawerLayout.setDrawerLockMode(androidx.drawerlayout.widget.DrawerLayout.LOCK_MODE_UNLOCKED);
                }
            });

            LikConfigsSelect.setOnItemLongClickListener((parent, view, position, id) -> {
                if (position < 0 || position >= likedConfigList.size()) return true;
                String selectedConfig = likedConfigList.get(position);
                AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                        .setTitle("Избранный ключ")
                        .setNeutralButton("Удалить из избранного", (d, which) -> {
                            likedConfigList.remove(position);
                            likedConfItems.remove(position);
                            saveLikedConfigsToPrefs();
                            if (likedAdapter != null) {
                                likedAdapter.notifyDataSetChanged();
                            }
                            Toast.makeText(MainActivity.this, "Удалено из избранного!", Toast.LENGTH_SHORT).show();
                        })
                        .setPositiveButton("Копировать", (d, which) -> {
                            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            ClipData clip = ClipData.newPlainText("Copied VLESS", selectedConfig);
                            if (clipboard != null) {
                                clipboard.setPrimaryClip(clip);
                                Toast.makeText(MainActivity.this, "Ссылка скопирована!", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("Пинг", (d, which) -> {
                            if (position >= 0 && position < likedConfItems.size()) {
                                LikedConfAdapter.LikedConfItem item = likedConfItems.get(position);
                                item.setPing("...");
                                if (likedAdapter != null) {
                                    likedAdapter.notifyDataSetChanged();
                                }
                                pingLikedItem(item, selectedConfig);
                            }
                        })
                        .create();
                dialog.setOnShowListener(dialogInterface -> {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ContextCompat.getColor(this, R.color.blue));
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
                });
                dialog.show();
                return true;
            });
        }
        loadLikedConfigs();

        OpenMoreVPN.setOnClickListener(view -> {
            manyvless.setVisibility(View.VISIBLE);
            if (drawerLayout != null) {
                drawerLayout.closeDrawers();
                drawerLayout.setDrawerLockMode(androidx.drawerlayout.widget.DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
            }
        });

        nazads.setOnClickListener(view -> {
            manyvless.setVisibility(View.GONE);
            CloseKeyBoard();
            if (drawerLayout != null) {
                drawerLayout.setDrawerLockMode(androidx.drawerlayout.widget.DrawerLayout.LOCK_MODE_UNLOCKED);
            }
        });

        if (addconfigs != null) {
            addconfigs.setOnClickListener(v -> {
                if (isVpnRunning()) {
                    Toast.makeText(this, "Отключите VPN для добавления конфигов!", Toast.LENGTH_SHORT).show();
                    return;
                }
                showAddConfigDialog();
            });
        }

        saveConfigs.setOnItemClickListener((parent, view, position, id) -> {
            if (isVpnRunning()) {
                Toast.makeText(this, "Отключите VPN для смены конфига!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (position < 0 || position >= filteredConfigList.size()) return;
            String selectedConfig = filteredConfigList.get(position);
            vlessconnect_text.setText(selectedConfig);
            getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit().putString("vless_link", selectedConfig).apply();
            manyvless.setVisibility(View.GONE);
            CloseKeyBoard();
            if (drawerLayout != null) {
                drawerLayout.closeDrawers();
                drawerLayout.setDrawerLockMode(androidx.drawerlayout.widget.DrawerLayout.LOCK_MODE_UNLOCKED);
            }
        });

        saveConfigs.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= filteredConfigList.size()) return true;
            String configToCopy = filteredConfigList.get(position);
            if (isVpnRunning()) {
                AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                        .setTitle("Что сделать с данным ключом")
                        .setPositiveButton("Копировать", (d, which) -> {
                            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            ClipData clip = ClipData.newPlainText("Copied VLESS", configToCopy);
                            if (clipboard != null) {
                                clipboard.setPrimaryClip(clip);
                                Toast.makeText(MainActivity.this, "Ссылка скопирована!", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("В избранное", (d, which) -> {
                            if (likedConfigList.contains(configToCopy)) {
                                Toast.makeText(MainActivity.this, "Ключ уже в избранном!", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            likedConfigList.add(0, configToCopy);
                            saveLikedConfigsToPrefs();
                            LikedConfAdapter.LikedConfItem newItem = new LikedConfAdapter.LikedConfItem(getVlessTitle(configToCopy), "...");
                            likedConfItems.add(0, newItem);
                            if (likedAdapter != null) {
                                likedAdapter.notifyDataSetChanged();
                            }
                            pingLikedItem(newItem, configToCopy);
                            Toast.makeText(MainActivity.this, "Добавлено в избранное!", Toast.LENGTH_SHORT).show();
                        })
                        .setNeutralButton("Отмена", null)
                        .create();
                dialog.setOnShowListener(dialogInterface -> {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ContextCompat.getColor(this, R.color.blue));
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
                });
                dialog.show();
                return true;
            }
            AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                    .setTitle("Что сделать с данным ключом")
                    .setNeutralButton("Удалить", (d, which) -> {
                        if (isVpnRunning()) {
                            Toast.makeText(this, "Отключите VPN для удаления конфигов!", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String configToRemove = configToCopy;
                        configList.remove(configToRemove);
                        saveConfigsToPrefs();

                        int indexInLiked = likedConfigList.indexOf(configToRemove);
                        if (indexInLiked != -1) {
                            likedConfigList.remove(indexInLiked);
                            if (indexInLiked < likedConfItems.size()) {
                                likedConfItems.remove(indexInLiked);
                            }
                            saveLikedConfigsToPrefs();
                            if (likedAdapter != null) {
                                likedAdapter.notifyDataSetChanged();
                            }
                        }

                        filterConfigs(serchText != null ? serchText.getText().toString() : "");

                        String currentText = vlessconnect_text != null ? vlessconnect_text.getText().toString().trim() : "";
                        if (currentText.equalsIgnoreCase(configToRemove) || configList.isEmpty()) {
                            getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit().putString("vless_link", "").apply();
                            if (vlessconnect_text != null) {
                                vlessconnect_text.setText("");
                            }
                            dataList.clear();
                            if (adapter != null) {
                                adapter.notifyDataSetChanged();
                            }
                        }
                    })
                    .setNegativeButton("В избранное", (d, which) -> {
                        if (likedConfigList.contains(configToCopy)) {
                            Toast.makeText(MainActivity.this, "Ключ уже в избранном!", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        likedConfigList.add(0, configToCopy);
                        saveLikedConfigsToPrefs();
                        LikedConfAdapter.LikedConfItem newItem = new LikedConfAdapter.LikedConfItem(getVlessTitle(configToCopy), "...");
                        likedConfItems.add(0, newItem);
                        if (likedAdapter != null) {
                            likedAdapter.notifyDataSetChanged();
                        }
                        pingLikedItem(newItem, configToCopy);
                        Toast.makeText(MainActivity.this, "Добавлено в избранное!", Toast.LENGTH_SHORT).show();
                    })
                    .setPositiveButton("Копировать", (d, which) -> {
                        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        ClipData clip = ClipData.newPlainText("Copied VLESS", configToCopy);
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(clip);
                            Toast.makeText(MainActivity.this, "Ссылка скопирована!", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .create();
            dialog.setOnShowListener(dialogInterface -> {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ContextCompat.getColor(this, R.color.blue));
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
            });

            dialog.show();
            return true;
        });

        CheckBox fgCheck = findViewById(R.id.Foreground_services_check);
        if (fgCheck != null) {
            SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
            boolean isPersistent = prefs.getBoolean("persistent_notification", false);
            fgCheck.setChecked(isPersistent);

            fgCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
                prefs.edit().putBoolean("persistent_notification", isChecked).apply();
            });
        }

        updateBatteryOptimizationState();
        updateVpnTimestampsUI();

        listSettings.setOnItemLongClickListener((parent, view, position, id) -> {
            String itemText = dataList.get(position);
            int colonIdx = itemText.indexOf(':');
            if (colonIdx != -1) {
                if (isVpnRunning()) {
                    Toast.makeText(this, "Отключите VPN для редактирования параметров!", Toast.LENGTH_SHORT).show();
                    return true;
                }
                String paramName = itemText.substring(0, colonIdx).trim();
                String currentValue = itemText.substring(colonIdx + 1).trim();
                showEditParamDialog(paramName, currentValue);
                return true;
            }

            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Copied Text", itemText);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(MainActivity.this, "Текст скопирован!", Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        vpnPermissionLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) {
                startVpnService();
            } else {
                Toast.makeText(this, "Разрешение на VPN не получено", Toast.LENGTH_SHORT).show();
            }
        });

        btnStartVpn = findViewById(R.id.btnStartVpn);
        vlessconnect_text = findViewById(R.id.vlessconnect_text);

        LinearLayout serverPing = findViewById(R.id.server_ping);
        if (serverPing != null) {
            serverPing.setOnClickListener(v -> checkServerPing());
        }
        
        updateVpnButtonState();

        SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        String savedVless = prefs.getString("vless_link", "");

        vlessconnect_text.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateVlessDetails(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        if (!savedVless.isEmpty()) {
            vlessconnect_text.setText(savedVless);
            updateVlessDetails(savedVless);
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            androidx.core.graphics.Insets systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

            int finalTopMargin = systemBars.top;

            if (settingtxt != null) {
                LinearLayout.LayoutParams params1 = (LinearLayout.LayoutParams) settingtxt.getLayoutParams();
                params1.topMargin = finalTopMargin ;
                settingtxt.setLayoutParams(params1);
            }

            if (configtxt != null) {
                LinearLayout.LayoutParams params2 = (LinearLayout.LayoutParams) configtxt.getLayoutParams();
                params2.topMargin = finalTopMargin;
                configtxt.setLayoutParams(params2);
            }

            if (topcont != null) {
                LinearLayout.LayoutParams params3 = (LinearLayout.LayoutParams) topcont.getLayoutParams();
                params3.topMargin = 15;
                topcont.setLayoutParams(params3);
            }

            return insets;
        });

        btnStartVpn.setOnClickListener(view -> {
            CloseKeyBoard();
            vlessconnect_text.clearFocus();
            String vlessUrl = vlessconnect_text.getText().toString().trim();
            if (vlessUrl.isEmpty()) {
                Toast.makeText(this, "Нет ссылки vless://", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("vless_link", vlessUrl).apply();
            if (isVpnRunning()) {
                stopVpnService();
            } else {
                try {
                    checkNotificationPermissionAndStartVpn();
                } catch (Exception e) {
                    Toast.makeText(this, "Ошибка запуска VPN: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });

        addVlessTxt.setOnClickListener(view -> {
            if (isVpnRunning()) {
                Toast.makeText(this, "Отключите VPN для добавления конфигов!", Toast.LENGTH_SHORT).show();
                return;
            }
            openDocumentLauncher.launch(new String[]{"text/plain", "text/*"});
        });

        DeleteConfig.setOnClickListener(view -> {
            if (isVpnRunning()) {
                Toast.makeText(this, "Отключите VPN для удаления конфигов!", Toast.LENGTH_SHORT).show();
                return;
            }
            if ((configList == null || configList.isEmpty()) && (likedConfigList == null || likedConfigList.isEmpty())) {
                Toast.makeText(this, "Нет сохраненных ключей для удаления!", Toast.LENGTH_SHORT).show();
                return;
            }
            AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                    .setTitle("Удалить все ключи")
                    .setCancelable(false)
                    .setPositiveButton("Удалить", (d, which) -> {
                        if (isVpnRunning()) {
                            Toast.makeText(this, "Отключите VPN для удаления конфигов!", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        configList.clear();
                        saveConfigsToPrefs();
                        likedConfigList.clear();
                        likedConfItems.clear();
                        saveLikedConfigsToPrefs();
                        if (likedAdapter != null) {
                            likedAdapter.notifyDataSetChanged();
                        }
                        getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit().putString("vless_link", "").apply();
                        filterConfigs(serchText != null ? serchText.getText().toString() : "");
                        if (vlessconnect_text != null) {
                            vlessconnect_text.setText("");
                        }
                        dataList.clear();
                        if (adapter != null) {
                            adapter.notifyDataSetChanged();
                        }
                        Toast.makeText(this, "Все конфиги удалены", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Отмена", null)
                    .create();
            dialog.setOnShowListener(dialogInterface -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
            });
            dialog.show();
        });

        LinearLayout exportVlessTxt = findViewById(R.id.exportVlessTxt);
        if (exportVlessTxt != null) {
            exportVlessTxt.setOnClickListener(view -> {
                if (configList == null || configList.isEmpty()) {
                    Toast.makeText(this, "Нет сохраненных ключей для экспорта!", Toast.LENGTH_SHORT).show();
                    return;
                }

                AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                        .setTitle("Экспорт ключей")
                        .setMessage("Сохранить все ключи (" + configList.size() + " шт.) в .txt файл в папку Загрузки?")
                        .setPositiveButton("Сохранить", (d, which) -> exportVlessKeysToDownloads())
                        .setNegativeButton("Отмена", null)
                        .create();

                dialog.setOnShowListener(dialogInterface -> {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
                });

                dialog.show();
            });
        }

        if (closeedittext != null) {
            closeedittext.setVisibility(View.GONE);
            closeedittext.setOnClickListener(view -> {
                if (serchText != null) {
                    serchText.setText("");
                }
            });
        }

        if (serchText != null) {
            serchText.addTextChangedListener(new TextWatcher() {
                @Override
                public void afterTextChanged(Editable s) {}
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String query = (s != null) ? s.toString().trim() : "";
                    filterConfigs(query);
                    if (closeedittext != null) {
                        closeedittext.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                }
            });
        }

    }

    private void readVlessKeysFromUri(Uri uri) {
        if (isVpnRunning()) {
            Toast.makeText(this, "Отключите VPN для импорта ключей!", Toast.LENGTH_SHORT).show();
            return;
        }
        List<String> newKeys = new ArrayList<>();
        try (InputStream inputStream = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.regionMatches(true, 0, "vless://", 0, 8)) {
                    if (!configList.contains(trimmed) && !newKeys.contains(trimmed)) {
                        newKeys.add(trimmed);
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка чтения файла: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }
        if (newKeys.isEmpty()) {
            Toast.makeText(this, "Новые ключи vless:// не найдены!", Toast.LENGTH_LONG).show();
            return;
        }
        if (newKeys.size() > 150) {
            AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                    .setTitle("Превышен лимит!")
                    .setMessage("В файле найдено " + newKeys.size() + " ключей. Добавить первые 150?")
                    .setPositiveButton("Добавить 150", (d, which) -> {
                        importKeysList(newKeys.subList(0, 150));
                    })
                    .setNegativeButton("Отмена", null)
                    .create();
            dialog.setOnShowListener(dialogInterface -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
            });
            dialog.show();
        } else {
            importKeysList(newKeys);
        }
    }

    private void importKeysList(List<String> keysToImport) {
        if (keysToImport == null || keysToImport.isEmpty()) return;

        for (int i = keysToImport.size() - 1; i >= 0; i--) {
            configList.add(0, keysToImport.get(i));
        }

        saveConfigsToPrefs();
        filterConfigs(serchText != null ? serchText.getText().toString() : "");

        String firstKey = keysToImport.get(0);
        if (vlessconnect_text != null) {
            vlessconnect_text.setText(firstKey);
            updateVlessDetails(firstKey);
        }

        Toast.makeText(this, "Импортировано ключей: " + keysToImport.size(), Toast.LENGTH_SHORT).show();
    }

    private void exportVlessKeysToDownloads() {
        if (configList == null || configList.isEmpty()) {
            Toast.makeText(this, "Нет сохраненных ключей для экспорта!", Toast.LENGTH_SHORT).show();
            return;
        }

        String dateStr = new java.text.SimpleDateFormat("dd_MM_yyyy_HHmm", java.util.Locale.getDefault()).format(new java.util.Date());
        String fileName = "Vless_Keys_" + dateStr + ".txt";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            android.content.ContentValues values = new android.content.ContentValues();
            values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS);

            Uri uri = getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (java.io.OutputStream os = getContentResolver().openOutputStream(uri);
                     java.io.BufferedWriter writer = new java.io.BufferedWriter(new java.io.OutputStreamWriter(os, java.nio.charset.StandardCharsets.UTF_8))) {
                    for (int i = 0; i < configList.size(); i++) {
                        writer.write(configList.get(i));
                        if (i < configList.size() - 1) {
                            writer.newLine();
                            writer.newLine();
                        }
                    }
                    Toast.makeText(this, "Файл сохранен в Загрузки:\n" + fileName, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Ошибка сохранения файла: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Ошибка создания файла в Загрузках", Toast.LENGTH_SHORT).show();
            }
        } else {
            java.io.File downloadDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
            if (!downloadDir.exists()) {
                downloadDir.mkdirs();
            }
            java.io.File file = new java.io.File(downloadDir, fileName);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(file);
                 java.io.BufferedWriter writer = new java.io.BufferedWriter(new java.io.OutputStreamWriter(fos, java.nio.charset.StandardCharsets.UTF_8))) {
                for (int i = 0; i < configList.size(); i++) {
                    writer.write(configList.get(i));
                    if (i < configList.size() - 1) {
                        writer.newLine();
                        writer.newLine();
                    }
                }
                Toast.makeText(this, "Файл сохранен в Загрузки:\n" + fileName, Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Ошибка сохранения файла: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void CloseKeyBoard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            View view = getCurrentFocus();
            if (view != null && view.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
            if (getWindow() != null && getWindow().getDecorView() != null) {
                imm.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(), 0);
            }
        }
    }

    private boolean isVpnRunning() {
        if (MyVpnService.isRunning) {
            return true;
        }
        SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        return prefs.getBoolean("service_running", false);
    }

    private void checkNotificationPermissionAndStartVpn() {
        Log.d(TAG, "checkNotificationPermissionAndStartVpn() вызван");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionHelper.check(android.Manifest.permission.POST_NOTIFICATIONS, status -> {
                Log.d(TAG, "POST_NOTIFICATIONS result status=" + status);
                prepareAndStartVpn();
            });
        } else {
            prepareAndStartVpn();
        }
    }

    private void prepareAndStartVpn() {
        Log.d(TAG, "prepareAndStartVpn() вызван");
        Intent intent = VpnService.prepare(this);
        if (intent != null) {
            Log.i(TAG, "Запрос разрешения VpnService.prepare()...");
            vpnPermissionLauncher.launch(intent);
        } else {
            Log.i(TAG, "VpnService.prepare() вернул null — разрешение уже получено");
            startVpnService();
        }
    }

    private void startVpnService() {
        String vlessUrl = vlessconnect_text.getText().toString().trim();
        String configJson;
        try {
            configJson = VlessParser.parseToSingBoxConfig(vlessUrl);
            Log.i(TAG, "Сгенерирован sing-box JSON для VLESS:\n" + configJson);
        } catch (Exception e) {
            Log.e(TAG, "Ошибка парсинга VLESS ссылки", e);
            Toast.makeText(this, "Ошибка VLESS ссылки: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        Log.i(TAG, "Запуск службы MyVpnService с VLESS...");
        Intent intent = new Intent(this, MyVpnService.class);
        intent.putExtra("config_json", configJson);
        ContextCompat.startForegroundService(this, intent);

        String nowStr = new java.text.SimpleDateFormat("HH:mm | dd.MM.yyyy", java.util.Locale.getDefault()).format(new java.util.Date());
        getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit()
                .putBoolean("service_running", true)
                .putString("vpn_start_time", nowStr)
                .putString("vpn_stop_time", "")
                .apply();

        if (btnStartVpn != null) {
            btnStartVpn.setImageResource(R.drawable.baseline_power_settings_new_24);
        }
        updateVpnTimestampsUI();
    }

    private void stopVpnService() {
        Log.i(TAG, "Остановка службы MyVpnService...");
        Intent intent = new Intent(this, MyVpnService.class);
        intent.setAction("STOP");
        startService(intent);
        stopService(new Intent(this, MyVpnService.class));

        String nowStr = new java.text.SimpleDateFormat("HH:mm | dd.MM.yyyy", java.util.Locale.getDefault()).format(new java.util.Date());
        getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit()
                .putBoolean("service_running", false)
                .putString("vpn_stop_time", nowStr)
                .apply();

        if (btnStartVpn != null) {
            btnStartVpn.setImageResource(R.drawable.baseline_power_settings_new_24_red);
        }
        updateVpnTimestampsUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSystemBar();
        updateVpnButtonState();
        updateBatteryOptimizationState();
        updateVpnTimestampsUI();
    }

    private void updateVpnTimestampsUI() {
        TextView startText = findViewById(R.id.startVPN_text);
        TextView stopText = findViewById(R.id.stopVPN_text);
        if (startText != null && stopText != null) {
            SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
            String startTime = prefs.getString("vpn_start_time", "");
            String stopTime = prefs.getString("vpn_stop_time", "");

            if (!startTime.isEmpty()) {
                startText.setText("Запуск: " + startTime);
            } else {
                startText.setText("Запуск: ");
            }

            if (!stopTime.isEmpty()) {
                stopText.setText("Стоп: " + stopTime);
            } else {
                stopText.setText("Стоп: ");
            }
        }
    }

    private void updateVpnButtonState() {
        if (btnStartVpn != null) {
            if (isVpnRunning()) {
                btnStartVpn.setImageResource(R.drawable.baseline_power_settings_new_24);
            } else {
                btnStartVpn.setImageResource(R.drawable.baseline_power_settings_new_24_red);
            }
        }
    }

    private void updateVlessDetails(String url) {
        dataList.clear();
        dataList.addAll(VlessParser.parseDetails(url));
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void showAddConfigDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_input, null);
        EditText etInput = dialogView.findViewById(R.id.etInput);

        AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                .setTitle("Добавить ключ")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Добавить", (d, which) -> {
                    String userInput = etInput.getText().toString().trim();
                    if (userInput.startsWith("vless://")) {
                        if (configList.contains(userInput)) {
                            Toast.makeText(MainActivity.this, "Такой конфиг уже существует!", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        configList.add(0, userInput);
                        saveConfigsToPrefs();
                        filterConfigs(serchText != null ? serchText.getText().toString() : "");
                        vlessconnect_text.setText(userInput);
                        getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit().putString("vless_link", userInput).apply();
                    } else {
                        Toast.makeText(this, "Ошибка: ссылка должна начинаться с vless://", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
        });
        dialog.show();
    }

    private void checkServerPing() {
        String currentVless = vlessconnect_text.getText().toString().trim();
        if (currentVless.isEmpty() || !currentVless.startsWith("vless://")) {
            Toast.makeText(this, "Добавьте ссылку vless://", Toast.LENGTH_SHORT).show();
            return;
        }

        String serverHost = "";
        int serverPort = 443;
        try {
            String mainPart = currentVless.substring(8);
            int hashIdx = mainPart.indexOf('#');
            if (hashIdx != -1) mainPart = mainPart.substring(0, hashIdx);
            int atIdx = mainPart.indexOf('@');
            if (atIdx != -1) {
                String rest = mainPart.substring(atIdx + 1);
                int queryIdx = rest.indexOf('?');
                String hostAndPort = (queryIdx != -1) ? rest.substring(0, queryIdx) : rest;
                int colonIdx = hostAndPort.lastIndexOf(':');
                if (colonIdx != -1) {
                    serverHost = hostAndPort.substring(0, colonIdx);
                    serverPort = Integer.parseInt(hostAndPort.substring(colonIdx + 1));
                } else {
                    serverHost = hostAndPort;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing server for ping", e);
        }

        if (serverHost.isEmpty()) {
            Toast.makeText(this, "Не удалось определить адрес сервера", Toast.LENGTH_SHORT).show();
            return;
        }

        final String finalHost = serverHost;
        final int finalPort = serverPort;

        new Thread(() -> {
            long startTime = System.currentTimeMillis();
            long pingTime = -1;
            boolean success = false;
            try (java.net.Socket socket = new java.net.Socket()) {
                socket.connect(new java.net.InetSocketAddress(finalHost, finalPort), 5000);
                pingTime = System.currentTimeMillis() - startTime;
                success = true;
            } catch (Exception e) {
                success = false;
            }

            long finalPing = pingTime;
            boolean finalSuccess = success;

            runOnUiThread(() -> {
                String message = finalSuccess ? (finalPing + " мс") : "Сервер недоступен (тайм-аут)";
                AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                        .setTitle("Пинг: " + finalHost)
                        .setMessage(message)
                        .setPositiveButton("Закрыть", null)
                        .setNegativeButton("Повторить", (d, which) -> checkServerPing())
                        .create();
                dialog.setOnShowListener(dialogInterface -> {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(MainActivity.this, R.color.blue));
                });

                dialog.show();
            });
        }).start();
    }

    private String getVlessTitle(String vlessUrl) {
        if (vlessUrl == null || vlessUrl.trim().isEmpty()) return "";
        int hashIdx = vlessUrl.indexOf('#');
        if (hashIdx != -1 && hashIdx < vlessUrl.length() - 1) {
            String rawRemark = vlessUrl.substring(hashIdx + 1);
            try {
                return java.net.URLDecoder.decode(rawRemark, java.nio.charset.StandardCharsets.UTF_8.name());
            } catch (Exception e) {
                return rawRemark;
            }
        }
        HostPort hp = parseHostAndPort(vlessUrl);
        if (hp != null && hp.host != null && !hp.host.isEmpty()) {
            return hp.host;
        }
        return vlessUrl;
    }

    private static class HostPort {
        String host;
        int port;
        HostPort(String host, int port) {
            this.host = host;
            this.port = port;
        }
    }

    private HostPort parseHostAndPort(String vlessUrl) {
        if (vlessUrl == null || !vlessUrl.startsWith("vless://")) return null;
        try {
            String mainPart = vlessUrl.substring(8);
            int hashIdx = mainPart.indexOf('#');
            if (hashIdx != -1) mainPart = mainPart.substring(0, hashIdx);
            int atIdx = mainPart.indexOf('@');
            if (atIdx != -1) {
                String rest = mainPart.substring(atIdx + 1);
                int queryIdx = rest.indexOf('?');
                String hostAndPort = (queryIdx != -1) ? rest.substring(0, queryIdx) : rest;
                int colonIdx = hostAndPort.lastIndexOf(':');
                if (colonIdx != -1) {
                    String host = hostAndPort.substring(0, colonIdx);
                    int port = Integer.parseInt(hostAndPort.substring(colonIdx + 1));
                    return new HostPort(host, port);
                } else {
                    return new HostPort(hostAndPort, 443);
                }
            }
        } catch (Exception e) {
        }
        return null;
    }

    private void pingLikedItem(LikedConfAdapter.LikedConfItem item, String vlessUrl) {
        HostPort hp = parseHostAndPort(vlessUrl);
        if (hp == null || hp.host == null || hp.host.isEmpty()) {
            item.setPing("Н/Д");
            if (likedAdapter != null) likedAdapter.notifyDataSetChanged();
            return;
        }

        new Thread(() -> {
            long startTime = System.currentTimeMillis();
            long pingTime = -1;
            boolean success = false;
            try (java.net.Socket socket = new java.net.Socket()) {
                socket.connect(new java.net.InetSocketAddress(hp.host, hp.port), 4000);
                pingTime = System.currentTimeMillis() - startTime;
                success = true;
            } catch (Exception ignored) {}

            final String pingResult = success ? (pingTime + " мс") : "Тайм-аут";
            runOnUiThread(() -> {
                item.setPing(pingResult);
                if (likedAdapter != null) {
                    likedAdapter.notifyDataSetChanged();
                }
            });
        }).start();
    }

    private void saveLikedConfigsToPrefs() {
        SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        org.json.JSONArray jsonArray = new org.json.JSONArray(likedConfigList);
        prefs.edit().putString("liked_configs_json", jsonArray.toString()).apply();
    }

    private void loadLikedConfigs() {
        likedConfigList.clear();
        likedConfItems.clear();
        SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        String savedJson = prefs.getString("liked_configs_json", "[]");
        try {
            org.json.JSONArray jsonArray = new org.json.JSONArray(savedJson);
            for (int i = 0; i < jsonArray.length(); i++) {
                likedConfigList.add(jsonArray.getString(i));
            }
        } catch (Exception e) {
        }

        for (String config : likedConfigList) {
            LikedConfAdapter.LikedConfItem item = new LikedConfAdapter.LikedConfItem(getVlessTitle(config), "...");
            likedConfItems.add(item);
            pingLikedItem(item, config);
        }

        if (likedAdapter != null) {
            likedAdapter.notifyDataSetChanged();
        }
    }

    private void showEditParamDialog(String paramName, String currentValue) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_input, null);
        EditText etInput = dialogView.findViewById(R.id.etInput);
        if (etInput != null) {
            etInput.setHint(paramName);
            etInput.setText(currentValue);
            etInput.setSelection(currentValue.length());
        }

        AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                .setTitle("Изменить " + paramName)
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Сохранить", (d, which) -> {
                    if (etInput == null) return;
                    String newValue = etInput.getText().toString().trim();
                    if (newValue.isEmpty()) {
                        Toast.makeText(this, "Значение не может быть пустым", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String currentVless = vlessconnect_text.getText().toString().trim();
                    if (!currentVless.startsWith("vless://")) {
                        return;
                    }
                    String updatedVless = VlessParser.updateParamInVlessUrl(currentVless, paramName, newValue);
                    int indexInList = configList.indexOf(currentVless);
                    if (indexInList != -1) {
                        configList.set(indexInList, updatedVless);
                    } else {
                        configList.add(0, updatedVless);
                    }
                    saveConfigsToPrefs();

                    int indexInLiked = likedConfigList.indexOf(currentVless);
                    if (indexInLiked != -1) {
                        likedConfigList.set(indexInLiked, updatedVless);
                        saveLikedConfigsToPrefs();
                        if (indexInLiked < likedConfItems.size()) {
                            LikedConfAdapter.LikedConfItem item = likedConfItems.get(indexInLiked);
                            item.setTitle(getVlessTitle(updatedVless));
                            item.setPing("...");
                            if (likedAdapter != null) {
                                likedAdapter.notifyDataSetChanged();
                            }
                            pingLikedItem(item, updatedVless);
                        }
                    }

                    filterConfigs(serchText != null ? serchText.getText().toString() : "");
                    vlessconnect_text.setText(updatedVless);
                    getSharedPreferences("vpn_prefs", MODE_PRIVATE).edit().putString("vless_link", updatedVless).apply();
                    updateVlessDetails(updatedVless);
                    Toast.makeText(this, paramName + " изменен", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Копировать", (d, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("Copied " + paramName, currentValue);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(MainActivity.this, "Текст скопирован!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ContextCompat.getColor(this, R.color.blue));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.blue));
        });

        dialog.show();
    }

    private void loadSavedConfigs() {
        configList.clear();
        SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        String savedJson = prefs.getString("saved_configs_json", "[]");
        try {
            org.json.JSONArray jsonArray = new org.json.JSONArray(savedJson);
            for (int i = 0; i < jsonArray.length(); i++) {
                configList.add(jsonArray.getString(i));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading saved configs", e);
        }
        filterConfigs(serchText != null ? serchText.getText().toString() : "");
    }

    private void filterConfigs(String query) {
        filteredConfigList.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredConfigList.addAll(configList);
        } else {
            String lowerQuery = query.toLowerCase().trim();
            for (String config : configList) {
                if (config.toLowerCase().contains(lowerQuery)) {
                    filteredConfigList.add(config);
                }
            }
        }
        if (configAdapter != null) {
            configAdapter.notifyDataSetChanged();
        }
    }

    private void saveConfigsToPrefs() {
        SharedPreferences prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        org.json.JSONArray jsonArray = new org.json.JSONArray(configList);
        prefs.edit().putString("saved_configs_json", jsonArray.toString()).apply();
    }

    private void updateBatteryOptimizationState() {
        CheckBox batteryCheck = findViewById(R.id.ignore_battery_optimizate);
        if (batteryCheck != null) {
            boolean isIgnoring = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null) {
                    isIgnoring = pm.isIgnoringBatteryOptimizations(getPackageName());
                }
            }

            batteryCheck.setOnCheckedChangeListener(null);
            batteryCheck.setChecked(isIgnoring);

            batteryCheck.setOnClickListener(v -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
                    boolean currentlyIgnoring = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
                    if (!currentlyIgnoring) {
                        try {
                            Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        } catch (Exception e) {
                            try {
                                Intent intent = new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                                startActivity(intent);
                            } catch (Exception ignored) {}
                        }
                    } else {
                        try {
                            Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        } catch (Exception ignored) {}
                    }
                }
            });
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(this::updateSystemBar);
    }

    private void updateSystemBar() {
        int windowWidthPx = (int) (getResources().getConfiguration().screenWidthDp * getResources().getDisplayMetrics().density);
        View sideMenu = findViewById(R.id.sideMenu);
        if (sideMenu != null) {
            android.view.ViewGroup.LayoutParams params = sideMenu.getLayoutParams();
            params.width = (int) (windowWidthPx * 0.75);
            sideMenu.setLayoutParams(params);
        }
        View rightSideMenu = findViewById(R.id.rightSideMenu);
        if (rightSideMenu != null) {
            android.view.ViewGroup.LayoutParams params = rightSideMenu.getLayoutParams();
            params.width = (int) (windowWidthPx * 0.75);
            rightSideMenu.setLayoutParams(params);
        }
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
    }
}
