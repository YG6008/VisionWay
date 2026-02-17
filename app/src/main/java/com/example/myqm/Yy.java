package com.example.myqm;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

public class Yy extends Fragment {
    private VibrationHelper vibrationHelper;

    private Spinner yysz;
    private TextView dqyy3;
    private TextView fontSizeValue;
    private TextView voiceSpeedValue;
    private TextView vibrationIntensityValue;

    private final String[] languages = {"简体中文", "维吾尔语", "哈萨克语", "蒙古语", "柯尔克孜语"};
    private String defaultLanguage = "简体中文";
    private String secondLanguage = "维吾尔语";
    private boolean isInitializing = true; // 标记是否正在初始化
    private List<String> spinnerLanguages = new ArrayList<>(); // Spinner中的语言列表（原始中文名称）

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 根据当前语言加载对应的布局文件
        View view = inflater.inflate(LayoutResourceManager.getYyLayout(requireContext()), container, false);
        
        // 语言设置已移除"保存语言偏好"功能，现在默认保存语言设置

        // 初始化控件
        yysz = view.findViewById(R.id.yysz);
        // 默认语言固定为简体中文
        android.widget.ProgressBar vpProgress = view.findViewById(R.id.voice_pack_progress);
        TextView vpStatus = view.findViewById(R.id.voice_pack_status);
        dqyy3 = view.findViewById(R.id.dqyy3);
        fontSizeValue = view.findViewById(R.id.font_size_value);
        voiceSpeedValue = view.findViewById(R.id.voice_speed_value);
        vibrationIntensityValue = view.findViewById(R.id.vibration_intensity_value);

        TextView mryy = view.findViewById(R.id.default_lang_value);
        mryy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrationHelper.vibrate(30);
                ModernDialog.showShort(getContext(), "系统语言无法改变");
            }
        });


        // Insets 适配
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets n = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(0, s.top, 0, n.bottom);
            return insets;
        });

        // 初始化震动器
        vibrationHelper = new VibrationHelper(requireContext());

        // --- 设置事件监听器 ---

        // 字体大小调节
        View fontSizeRow = view.findViewById(R.id.font_size_row);
        if (fontSizeRow != null) {
            fontSizeRow.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                showFontSizeDialog();
            });
            updateFontSizeDisplay();
        }

        // 语音速度调节
        View voiceSpeedRow = view.findViewById(R.id.voice_speed_row);
        if (voiceSpeedRow != null) {
            voiceSpeedRow.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                showVoiceSpeedDialog();
            });
            updateVoiceSpeedDisplay();
        }

        // 震动强度调节
        View vibrationIntensityRow = view.findViewById(R.id.vibration_intensity_row);
        if (vibrationIntensityRow != null) {
            vibrationIntensityRow.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                showVibrationIntensityDialog();
            });
            updateVibrationIntensityDisplay();
        }

        // 同步当前语言状态
        String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        if (currentLang == null || currentLang.isEmpty()) {
            currentLang = "简体中文";
            LayoutResourceManager.setCurrentLanguage(requireContext(), currentLang);
        }
        
        // 语言设置已移除"保存语言偏好"功能，现在默认保存语言设置
        
        // --- 配置Spinner ---
        // 先设置监听器（但isInitializing为true，所以不会触发弹窗）
        setupSpinnerListener();
        
        // 更新Spinner（此时isInitializing仍为true，即使触发onItemSelected也不会弹窗）
        updateLanguageSpinner();
        
        // 设置当前语言显示（与Spinner显示一致）
        updateCurrentLanguageDisplay();
        
        // 标记初始化完成（必须在所有初始化完成后才设置为false）
        isInitializing = false;

        defaultLanguage = "简体中文";

        return view;
    }

    // --- 辅助方法 ---

    /**
     * 设置Spinner选择监听器
     */
    private void setupSpinnerListener() {
        yysz.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // 忽略初始化时的自动触发事件
                if (isInitializing) {
                    android.util.Log.d("Yy", "忽略初始化时的Spinner选择事件，position: " + position);
                    return;
                }
                
                android.util.Log.d("Yy", "Spinner选择事件触发，position: " + position + ", isInitializing: " + isInitializing);
                
                
                vibrationHelper.vibrate(30);
                // 获取原始语言名称
                String selectedLanguage = spinnerLanguages.get(position);
                
                // 检查是否真的是语言切换
                String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
                android.util.Log.d("Yy", "=== 语言选择事件 ===");
                android.util.Log.d("Yy", "选择的语言: " + selectedLanguage);
                android.util.Log.d("Yy", "当前保存的语言: " + currentLang);
                android.util.Log.d("Yy", "Spinner位置: " + position);
                android.util.Log.d("Yy", "Spinner总数: " + spinnerLanguages.size());
                android.util.Log.d("Yy", "Spinner列表: " + spinnerLanguages.toString());
                
                // 如果选择的是简体中文，且当前也是简体中文，才提示
                if ("简体中文".equals(selectedLanguage) && "简体中文".equals(currentLang)) {
                    ModernDialog.showShort(getContext(), "当前已经是" + selectedLanguage);
                    return;
                }
                
                // 对于其他语言，如果当前语言也是该语言，才提示
                if (selectedLanguage.equals(currentLang) && !"简体中文".equals(selectedLanguage)) {
                    ModernDialog.showShort(getContext(), "当前已经是" + selectedLanguage);
                    return;
                }
                
                // 设置当前语言
                LayoutResourceManager.setCurrentLanguage(requireContext(), selectedLanguage);
                
                // 验证语言是否保存成功
                String savedLang = LayoutResourceManager.getCurrentLanguage(requireContext());
                android.util.Log.d("Yy", "语言切换: " + currentLang + " -> " + selectedLanguage + ", 保存后: " + savedLang);
                
                // 如果保存失败，提示用户
                if (!selectedLanguage.equals(savedLang)) {
                    android.util.Log.e("Yy", "语言保存失败！期望: " + selectedLanguage + ", 实际: " + savedLang);
                    ModernDialog.showShort(getContext(), "语言设置失败，请重试");
                    return;
                }
                
                // 显示弹窗提示
                ModernDialog.showShort(getContext(), "正在切换到" + selectedLanguage + "...");
                
                // 重新创建整个Activity以加载新的布局文件
                // 语言设置现在默认保存，无需临时启用
                
                if (getActivity() != null) {
                    // 延迟一点时间，确保SharedPreferences已经保存
                    getView().postDelayed(() -> {
                        if (getActivity() != null) {
                            getActivity().recreate();
                        }
                        // recreate后，如果之前临时启用了保存偏好，现在恢复原状态
                        // 注意：这里不会执行，因为Activity已经被recreate了
                        // 所以我们需要在onResume中检查并恢复
                    }, 100);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        
        // Spinner点击监听器已移除，现在可以直接选择语言
    }


    /**
     * 更新当前语言显示，使其与Spinner选择联动
     */
    private void updateCurrentLanguageDisplay() {
        if (dqyy3 == null || yysz == null) return;
        
        try {
            // 获取Spinner当前选中的位置，从原始语言列表获取语言名称
            int selectedPosition = yysz.getSelectedItemPosition();
            if (selectedPosition >= 0 && selectedPosition < spinnerLanguages.size()) {
                String originalLanguage = spinnerLanguages.get(selectedPosition);
                // 只显示选择的语言
                dqyy3.setText(originalLanguage);
                dqyy3.setTextSize(24f);
            } else {
                dqyy3.setText("简体中文");
                dqyy3.setTextSize(24f);
            }
        } catch (Exception e) {
            dqyy3.setText("简体中文");
            dqyy3.setTextSize(24f);
        }
    }

    /**
     * 更新语言Spinner的适配器和内容
     * 未启用双语时：只显示简体中文，且禁用Spinner
     * 启用双语后：排除简体中文，显示其他语言，且启用Spinner
     */
    private void updateLanguageSpinner() {
        if (getActivity() == null || yysz == null) return;
        
        // 临时移除监听器，避免更新时触发弹窗
        // 注意：即使移除了监听器，setAdapter后Spinner仍可能触发一次选择事件
        // 所以我们需要确保isInitializing为true，或者完全移除监听器直到设置完成
        AdapterView.OnItemSelectedListener listener = yysz.getOnItemSelectedListener();
        yysz.setOnItemSelectedListener(null);
        
        spinnerLanguages.clear();
        // 显示所有语言选项
        for (String language : languages) {
            spinnerLanguages.add(language);
        }
        
        // 控制Spinner的启用/禁用
        updateSpinnerEnabledState();
        
        // 创建自定义适配器
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(getActivity(), LayoutResourceManager.getSpinnerItemLayout(requireContext()), spinnerLanguages) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = view.findViewById(android.R.id.text1);
                if (textView != null) {
                    String originalLang = spinnerLanguages.get(position);
                    // 显示原始语言名称
                    textView.setText(originalLang);
                    textView.setTextSize(18f);
                    // 确保文字不被省略，允许单行显示
                    textView.setSingleLine(true);
                    textView.setMaxLines(1);
                    textView.setEllipsize(null); // 禁用省略号
                }
                return view;
            }
            
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView textView = view.findViewById(android.R.id.text1);
                if (textView != null) {
                    String originalLang = spinnerLanguages.get(position);
                    // 下拉列表：显示语言名称
                    textView.setText(originalLang);
                    textView.setTextSize(18f);
                }
                return view;
            }
        };
        adapter.setDropDownViewResource(LayoutResourceManager.getSpinnerDropdownItemLayout(requireContext()));
        yysz.setAdapter(adapter);
        
        // 设置选中项（在恢复监听器之前设置，避免触发事件）
        String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        if (currentLang == null || currentLang.isEmpty()) {
            currentLang = "简体中文";
        }
        int index = spinnerLanguages.indexOf(currentLang);
        if (index >= 0) {
            // 先设置选中项（此时监听器为null，不会触发）
            yysz.setSelection(index, false); // false 表示不触发 onItemSelected
        } else {
            yysz.setSelection(0, false);
            currentLang = spinnerLanguages.get(0); // 使用第一个选项
        }
        
        // 延迟恢复监听器，确保setSelection完成
        // 使用post确保在UI更新完成后再恢复监听器
        yysz.post(() -> {
            if (listener != null && yysz != null) {
                yysz.setOnItemSelectedListener(listener);
            }
        });
        
        // 同步更新当前语言显示
        updateCurrentLanguageDisplay();
    }

    /**
     * 更新Spinner的启用状态（始终启用）
     */
    private void updateSpinnerEnabledState() {
        if (yysz == null) return;
        // Spinner始终启用
        yysz.setEnabled(true);
        yysz.setClickable(true);
        yysz.setBackgroundResource(R.drawable.spinner_background);
    }
    
    /**
     * 在Spinner中查找字符串并返回其索引，未找到则返回-1
     */
    private int getIndex(Spinner spinner, String myString) {
        if (myString == null || spinner.getAdapter() == null) {
            return -1;
        }
        for (int i = 0; i < spinner.getCount(); i++) {
            if (myString.equals(spinner.getItemAtPosition(i).toString())) {
                return i;
            }
        }
        return -1; // 未找到
    }

    private boolean isResumed = false;
    
    @Override
    public void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        if (getView() != null) {
            FontSizeHelper.applyFontSizeToView(getView());
        }
        // 只在首次resume时更新，避免频繁更新导致卡顿
        if (!isResumed) {
            // 临时设置isInitializing为true，防止updateLanguageSpinner触发onItemSelected
            boolean wasInitializing = isInitializing;
            isInitializing = true;
            
            // 同步当前语言状态
            String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
            if (currentLang == null || currentLang.isEmpty()) {
                currentLang = "简体中文";
                LayoutResourceManager.setCurrentLanguage(requireContext(), currentLang);
            }
            
            // 注意：不在onResume中清空语言设置
            // 因为onResume会在Fragment切换和Activity recreate时调用
            // 如果在这里清空语言设置，会导致用户刚选择的语言立即被重置
            // 语言设置清空只在应用退出时（Main.onStop/onDestroy）执行
            
            // 更新字体大小显示
            updateFontSizeDisplay();
            
            // 更新语音速度显示
            updateVoiceSpeedDisplay();
            
            // 更新震动强度显示
            updateVibrationIntensityDisplay();
            
            // 更新Spinner和当前语言显示
            if (yysz != null) {
                updateLanguageSpinner();
                updateCurrentLanguageDisplay();
            }
            
            // 恢复isInitializing状态
            isInitializing = wasInitializing;
            isResumed = true;
        }
    }
    
    @Override
    public void onPause() {
        super.onPause();
        isResumed = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }
    
    /**
     * 显示字体大小选择对话框
     */
    private void showFontSizeDialog() {
        String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_font_size, null);
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        builder.setCancelable(true);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框窗口
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            // 设置对话框宽度为屏幕宽度的85%
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenWidth = displayMetrics.widthPixels;
            
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (screenWidth * 0.85);
            params.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        // 确保标题字体大小一致
        TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        if (tvTitle != null) {
            tvTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 20f);
        }
        
        // 获取各个选项视图
        androidx.cardview.widget.CardView optionSmall = dialogView.findViewById(R.id.option_small);
        androidx.cardview.widget.CardView optionNormal = dialogView.findViewById(R.id.option_normal);
        androidx.cardview.widget.CardView optionLarge = dialogView.findViewById(R.id.option_large);
        
        TextView tvSmallLabel = dialogView.findViewById(R.id.tv_small_label);
        TextView tvNormalLabel = dialogView.findViewById(R.id.tv_normal_label);
        TextView tvLargeLabel = dialogView.findViewById(R.id.tv_large_label);
        
        View ivSmallCheck = dialogView.findViewById(R.id.iv_small_check);
        View ivNormalCheck = dialogView.findViewById(R.id.iv_normal_check);
        View ivLargeCheck = dialogView.findViewById(R.id.iv_large_check);
        
        // 设置文本（根据语言）
        final String[] sizes;
        if (currentLang.equals("维吾尔语")) {
            sizes = new String[]{"كىچىك", "ئادەتتىكى", "چوڭ"};
        } else if (currentLang.equals("哈萨克语")) {
            sizes = new String[]{"Кіші", "Қалыпты", "Үлкен"};
        } else if (currentLang.equals("蒙古语")) {
            sizes = new String[]{"Жижиг", "Хэвийн", "Том"};
        } else if (currentLang.equals("柯尔克孜语")) {
            sizes = new String[]{"Кичине", "Кадимки", "Чоң"};
        } else {
            sizes = new String[]{"小", "标准", "大"};
        }
        
        if (tvSmallLabel != null) {
            tvSmallLabel.setText(sizes[0]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvSmallLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        if (tvNormalLabel != null) {
            tvNormalLabel.setText(sizes[1]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvNormalLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        if (tvLargeLabel != null) {
            tvLargeLabel.setText(sizes[2]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvLargeLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        
        // 获取当前字体大小
        int currentSize = FontSizeManager.getFontSize(requireContext());
        
        // 更新选中状态的显示
        updateFontSizeOptionState(optionSmall, ivSmallCheck, currentSize == FontSizeManager.SIZE_SMALL);
        updateFontSizeOptionState(optionNormal, ivNormalCheck, currentSize == FontSizeManager.SIZE_NORMAL);
        updateFontSizeOptionState(optionLarge, ivLargeCheck, currentSize == FontSizeManager.SIZE_LARGE);
        
        // 设置点击事件
        optionSmall.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            FontSizeManager.setFontSize(requireContext(), FontSizeManager.SIZE_SMALL);
            // 更新所有选项的选中状态
            updateFontSizeOptionState(optionSmall, ivSmallCheck, true);
            updateFontSizeOptionState(optionNormal, ivNormalCheck, false);
            updateFontSizeOptionState(optionLarge, ivLargeCheck, false);
            updateFontSizeDisplay();
            ModernDialog.showShort(getContext(), "字体大小已设置为: " + sizes[0]);
            dialog.dismiss();
        });
        
        optionNormal.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            FontSizeManager.setFontSize(requireContext(), FontSizeManager.SIZE_NORMAL);
            // 更新所有选项的选中状态
            updateFontSizeOptionState(optionSmall, ivSmallCheck, false);
            updateFontSizeOptionState(optionNormal, ivNormalCheck, true);
            updateFontSizeOptionState(optionLarge, ivLargeCheck, false);
            updateFontSizeDisplay();
            ModernDialog.showShort(getContext(), "字体大小已设置为: " + sizes[1]);
            dialog.dismiss();
        });
        
        optionLarge.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            FontSizeManager.setFontSize(requireContext(), FontSizeManager.SIZE_LARGE);
            // 更新所有选项的选中状态
            updateFontSizeOptionState(optionSmall, ivSmallCheck, false);
            updateFontSizeOptionState(optionNormal, ivNormalCheck, false);
            updateFontSizeOptionState(optionLarge, ivLargeCheck, true);
            updateFontSizeDisplay();
            ModernDialog.showShort(getContext(), "字体大小已设置为: " + sizes[2]);
            dialog.dismiss();
        });
        
        // 关闭按钮点击事件
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 取消按钮点击事件
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 更新字体大小选项的选中状态
     */
    private void updateFontSizeOptionState(androidx.cardview.widget.CardView cardView, View checkView, boolean isSelected) {
        if (cardView == null || checkView == null) return;
        
        checkView.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        
        // 设置选中状态的背景
        if (isSelected) {
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#1A448AFF")); // 半透明蓝色背景
        } else {
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#FF1F232D")); // 默认深色背景
        }
    }
    
    /**
     * 更新字体大小显示
     */
    private void updateFontSizeDisplay() {
        if (fontSizeValue != null) {
            String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
            String fontSizeText = FontSizeManager.getFontSizeText(requireContext(), currentLang);
            fontSizeValue.setText(fontSizeText);
        }
    }
    
    /**
     * 显示语音速度选择对话框
     */
    private void showVoiceSpeedDialog() {
        String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_font_size, null);
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        builder.setCancelable(true);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框窗口
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenWidth = displayMetrics.widthPixels;
            
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (screenWidth * 0.85);
            params.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        // 修改标题
        TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        if (tvTitle != null) {
            if (currentLang.equals("维吾尔语")) {
                tvTitle.setText("ئاۋاز سۈرئىتى");
            } else if (currentLang.equals("哈萨克语")) {
                tvTitle.setText("Дауыс жылдамдығы");
            } else if (currentLang.equals("蒙古语")) {
                tvTitle.setText("Дууны хурд");
            } else if (currentLang.equals("柯尔克孜语")) {
                tvTitle.setText("Үн ылдамдыгы");
            } else {
                tvTitle.setText("语音速度");
            }
            // 确保标题字体大小一致
            tvTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 20f);
        }
        
        // 获取各个选项视图
        androidx.cardview.widget.CardView optionSlow = dialogView.findViewById(R.id.option_small);
        androidx.cardview.widget.CardView optionNormal = dialogView.findViewById(R.id.option_normal);
        androidx.cardview.widget.CardView optionFast = dialogView.findViewById(R.id.option_large);
        
        TextView tvSlowLabel = dialogView.findViewById(R.id.tv_small_label);
        TextView tvNormalLabel = dialogView.findViewById(R.id.tv_normal_label);
        TextView tvFastLabel = dialogView.findViewById(R.id.tv_large_label);
        
        View ivSlowCheck = dialogView.findViewById(R.id.iv_small_check);
        View ivNormalCheck = dialogView.findViewById(R.id.iv_normal_check);
        View ivFastCheck = dialogView.findViewById(R.id.iv_large_check);
        
        // 设置文本（根据语言）
        final String[] speeds;
        if (currentLang.equals("维吾尔语")) {
            speeds = new String[]{"ئاستا", "ئادەتتىكى", "تېز"};
        } else if (currentLang.equals("哈萨克语")) {
            speeds = new String[]{"Баяу", "Қалыпты", "Жылдам"};
        } else if (currentLang.equals("蒙古语")) {
            speeds = new String[]{"Удаан", "Хэвийн", "Хурдан"};
        } else if (currentLang.equals("柯尔克孜语")) {
            speeds = new String[]{"Жай", "Кадимки", "Тез"};
        } else {
            speeds = new String[]{"慢速", "正常", "快速"};
        }
        
        if (tvSlowLabel != null) {
            tvSlowLabel.setText(speeds[0]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvSlowLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        if (tvNormalLabel != null) {
            tvNormalLabel.setText(speeds[1]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvNormalLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        if (tvFastLabel != null) {
            tvFastLabel.setText(speeds[2]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvFastLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        
        // 获取当前语音速度
        int currentSpeed = VoiceSpeedManager.getVoiceSpeed(requireContext());
        
        // 更新选中状态的显示
        updateVoiceSpeedOptionState(optionSlow, ivSlowCheck, currentSpeed == VoiceSpeedManager.SPEED_SLOW);
        updateVoiceSpeedOptionState(optionNormal, ivNormalCheck, currentSpeed == VoiceSpeedManager.SPEED_NORMAL);
        updateVoiceSpeedOptionState(optionFast, ivFastCheck, currentSpeed == VoiceSpeedManager.SPEED_FAST);
        
        // 设置点击事件
        optionSlow.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            VoiceSpeedManager.setVoiceSpeed(requireContext(), VoiceSpeedManager.SPEED_SLOW);
            updateVoiceSpeedOptionState(optionSlow, ivSlowCheck, true);
            updateVoiceSpeedOptionState(optionNormal, ivNormalCheck, false);
            updateVoiceSpeedOptionState(optionFast, ivFastCheck, false);
            updateVoiceSpeedDisplay();
            ModernDialog.showShort(getContext(), "语音速度已设置为: " + speeds[0]);
            dialog.dismiss();
        });
        
        optionNormal.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            VoiceSpeedManager.setVoiceSpeed(requireContext(), VoiceSpeedManager.SPEED_NORMAL);
            updateVoiceSpeedOptionState(optionSlow, ivSlowCheck, false);
            updateVoiceSpeedOptionState(optionNormal, ivNormalCheck, true);
            updateVoiceSpeedOptionState(optionFast, ivFastCheck, false);
            updateVoiceSpeedDisplay();
            ModernDialog.showShort(getContext(), "语音速度已设置为: " + speeds[1]);
            dialog.dismiss();
        });
        
        optionFast.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            VoiceSpeedManager.setVoiceSpeed(requireContext(), VoiceSpeedManager.SPEED_FAST);
            updateVoiceSpeedOptionState(optionSlow, ivSlowCheck, false);
            updateVoiceSpeedOptionState(optionNormal, ivNormalCheck, false);
            updateVoiceSpeedOptionState(optionFast, ivFastCheck, true);
            updateVoiceSpeedDisplay();
            ModernDialog.showShort(getContext(), "语音速度已设置为: " + speeds[2]);
            dialog.dismiss();
        });
        
        // 关闭按钮点击事件
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 取消按钮点击事件
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 更新语音速度选项的视觉状态
     */
    private void updateVoiceSpeedOptionState(androidx.cardview.widget.CardView cardView, View checkView, boolean isSelected) {
        if (cardView == null || checkView == null) return;
        
        if (isSelected) {
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#1A448AFF"));
            checkView.setVisibility(View.VISIBLE);
        } else {
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#1F232D"));
            checkView.setVisibility(View.GONE);
        }
    }
    
    /**
     * 更新语音速度显示
     */
    private void updateVoiceSpeedDisplay() {
        if (voiceSpeedValue != null) {
            String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
            String speedText = VoiceSpeedManager.getVoiceSpeedText(requireContext(), currentLang);
            voiceSpeedValue.setText(speedText);
        }
    }
    
    /**
     * 显示震动强度选择对话框
     */
    private void showVibrationIntensityDialog() {
        String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_font_size, null);
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        builder.setCancelable(true);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框窗口
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenWidth = displayMetrics.widthPixels;
            
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (screenWidth * 0.85);
            params.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        // 修改标题
        TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        if (tvTitle != null) {
            if (currentLang.equals("维吾尔语")) {
                tvTitle.setText("تېرىتىش كۈچى");
            } else if (currentLang.equals("哈萨克语")) {
                tvTitle.setText("Дірілдеу күші");
            } else if (currentLang.equals("蒙古语")) {
                tvTitle.setText("Чичиргээний хүч");
            } else if (currentLang.equals("柯尔克孜语")) {
                tvTitle.setText("Титрөө күчү");
            } else {
                tvTitle.setText("震动强度");
            }
            // 确保标题字体大小一致
            tvTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 20f);
        }
        
        // 获取各个选项视图
        androidx.cardview.widget.CardView optionWeak = dialogView.findViewById(R.id.option_small);
        androidx.cardview.widget.CardView optionNormal = dialogView.findViewById(R.id.option_normal);
        androidx.cardview.widget.CardView optionStrong = dialogView.findViewById(R.id.option_large);
        
        TextView tvWeakLabel = dialogView.findViewById(R.id.tv_small_label);
        TextView tvNormalLabel = dialogView.findViewById(R.id.tv_normal_label);
        TextView tvStrongLabel = dialogView.findViewById(R.id.tv_large_label);
        
        View ivWeakCheck = dialogView.findViewById(R.id.iv_small_check);
        View ivNormalCheck = dialogView.findViewById(R.id.iv_normal_check);
        View ivStrongCheck = dialogView.findViewById(R.id.iv_large_check);
        
        // 设置文本（根据语言）
        final String[] intensities;
        if (currentLang.equals("维吾尔语")) {
            intensities = new String[]{"ئاجىز", "ئۆلچەملىك", "كۈچلۈك"};
        } else if (currentLang.equals("哈萨克语")) {
            intensities = new String[]{"Әлсіз", "Қалыпты", "Күшті"};
        } else if (currentLang.equals("蒙古语")) {
            intensities = new String[]{"Сулаб", "Хэвийн", "Хүчтэй"};
        } else if (currentLang.equals("柯尔克孜语")) {
            intensities = new String[]{"Алсыз", "Кадимки", "Күчтүү"};
        } else {
            intensities = new String[]{"弱", "标准", "强"};
        }
        
        if (tvWeakLabel != null) {
            tvWeakLabel.setText(intensities[0]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvWeakLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        if (tvNormalLabel != null) {
            tvNormalLabel.setText(intensities[1]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvNormalLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        if (tvStrongLabel != null) {
            tvStrongLabel.setText(intensities[2]);
            // 确保字体大小一致，不受FontSizeHelper影响
            tvStrongLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18f);
        }
        
        // 获取当前震动强度
        String currentIntensity = VibrationIntensityManager.getIntensity(requireContext());
        
        // 更新选中状态的显示
        updateVibrationIntensityOptionState(optionWeak, ivWeakCheck, VibrationIntensityManager.INTENSITY_WEAK.equals(currentIntensity));
        updateVibrationIntensityOptionState(optionNormal, ivNormalCheck, VibrationIntensityManager.INTENSITY_NORMAL.equals(currentIntensity));
        updateVibrationIntensityOptionState(optionStrong, ivStrongCheck, VibrationIntensityManager.INTENSITY_STRONG.equals(currentIntensity));
        
        // 设置点击事件
        optionWeak.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            VibrationIntensityManager.setIntensity(requireContext(), VibrationIntensityManager.INTENSITY_WEAK);
            updateVibrationIntensityOptionState(optionWeak, ivWeakCheck, true);
            updateVibrationIntensityOptionState(optionNormal, ivNormalCheck, false);
            updateVibrationIntensityOptionState(optionStrong, ivStrongCheck, false);
            updateVibrationIntensityDisplay();
            ModernDialog.showShort(getContext(), "震动强度已设置为: " + intensities[0]);
            dialog.dismiss();
        });
        
        optionNormal.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            VibrationIntensityManager.setIntensity(requireContext(), VibrationIntensityManager.INTENSITY_NORMAL);
            updateVibrationIntensityOptionState(optionWeak, ivWeakCheck, false);
            updateVibrationIntensityOptionState(optionNormal, ivNormalCheck, true);
            updateVibrationIntensityOptionState(optionStrong, ivStrongCheck, false);
            updateVibrationIntensityDisplay();
            ModernDialog.showShort(getContext(), "震动强度已设置为: " + intensities[1]);
            dialog.dismiss();
        });
        
        optionStrong.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            VibrationIntensityManager.setIntensity(requireContext(), VibrationIntensityManager.INTENSITY_STRONG);
            updateVibrationIntensityOptionState(optionWeak, ivWeakCheck, false);
            updateVibrationIntensityOptionState(optionNormal, ivNormalCheck, false);
            updateVibrationIntensityOptionState(optionStrong, ivStrongCheck, true);
            updateVibrationIntensityDisplay();
            ModernDialog.showShort(getContext(), "震动强度已设置为: " + intensities[2]);
            dialog.dismiss();
        });
        
        // 关闭按钮点击事件
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 取消按钮点击事件
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 更新震动强度选项的视觉状态
     */
    private void updateVibrationIntensityOptionState(androidx.cardview.widget.CardView cardView, View checkView, boolean isSelected) {
        if (cardView == null || checkView == null) return;
        
        if (isSelected) {
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#1A448AFF"));
            checkView.setVisibility(View.VISIBLE);
        } else {
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor("#1F232D"));
            checkView.setVisibility(View.GONE);
        }
    }
    
    /**
     * 更新震动强度显示
     */
    private void updateVibrationIntensityDisplay() {
        if (vibrationIntensityValue != null) {
            String intensity = VibrationIntensityManager.getIntensity(requireContext());
            String intensityText = VibrationIntensityManager.getIntensityDisplayText(requireContext(), intensity);
            vibrationIntensityValue.setText(intensityText);
        }
    }

    // applyGlobalLanguage方法已删除，因为现在通过切换XML文件来实现语言切换
}
